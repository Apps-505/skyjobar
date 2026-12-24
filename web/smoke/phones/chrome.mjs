// Chrome sur l'émulateur Android, piloté par son protocole d'inspection (CDP) à travers adb.
// openLocalChrome : sans émulateur, Chrome du poste réglé comme un téléphone.
import { execFileSync } from 'node:child_process'
import { writeFileSync } from 'node:fs'
import { READ_SCREEN } from './scenario.mjs'

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const adb = (...args) => execFileSync('adb', args, { encoding: 'utf8', timeout: 60000 })

// Juste après le démarrage de l'émulateur, Chrome peut ignorer l'adresse demandée ou se fermer : trois lancements.
async function openTab(url) {
    let tabs = []
    for (let attempt = 1; attempt <= 3; attempt++) {
        adb('shell', 'am force-stop com.android.chrome')
        adb('shell', `am start -W -n com.android.chrome/com.google.android.apps.chrome.Main -a android.intent.action.VIEW -d ${url}`)
        adb('forward', 'tcp:9222', 'localabstract:chrome_devtools_remote')
        const deadline = Date.now() + 45000
        while (Date.now() < deadline) {
            await sleep(1000)
            tabs = await fetch('http://localhost:9222/json/list', { signal: AbortSignal.timeout(5000) }).then((r) => r.json()).catch(() => [])
            const page = tabs.find((t) => t.type === 'page' && t.url.startsWith(url))
            if (page) return page
        }
        console.log(`Lancement ${attempt} de Chrome sans effet ; onglets : ${tabs.map((t) => t.url).join(', ') || 'aucun'}`)
    }
    throw new Error('Chrome n\'a pas ouvert le site')
}

export async function openChrome(url) {
    const page = await openTab(url)
    const send = await connect(page.webSocketDebuggerUrl)
    return drive(url, send, {
        // Tout l'écran du téléphone, clavier et barre de Chrome compris.
        async screenshot(name) {
            writeFileSync(`chrome-${name}.png`, execFileSync('adb', ['exec-out', 'screencap', '-p'], { maxBuffer: 1 << 26, timeout: 60000 }))
        },
        async close() {},
    })
}

export async function openLocalChrome(url) {
    const { chromium, devices } = await import('playwright')
    const browser = await chromium.launch()
    const context = await browser.newContext({ ...devices['Pixel 7'], locale: 'fr-FR' })
    const page = await context.newPage()
    const session = await context.newCDPSession(page)
    page.on('pageerror', (e) => console.log(`Erreur JavaScript : ${e.message}`))
    return drive(url, (method, params) => session.send(method, params), {
        screenshot: (name) => page.screenshot({ path: `local-${name}.png` }),
        close: () => browser.close(),
    })
}

async function connect(url) {
    const socket = new WebSocket(url)
    await new Promise((resolve, reject) => {
        socket.onopen = resolve
        socket.onerror = () => reject(new Error('connexion à Chrome impossible'))
    })
    const pending = new Map()
    let lastId = 0
    socket.onmessage = ({ data }) => {
        const message = JSON.parse(data)
        if (message.method === 'Runtime.exceptionThrown') {
            const { exception, text } = message.params.exceptionDetails
            console.log(`Erreur JavaScript : ${exception?.description ?? text}`.slice(0, 500))
        }
        pending.get(message.id)?.(message)
    }
    const send = (method, params = {}) => new Promise((resolve, reject) => {
        const id = ++lastId
        const timer = setTimeout(() => reject(new Error(`${method} : pas de réponse`)), 60000)
        pending.set(id, ({ result, error }) => {
            clearTimeout(timer)
            pending.delete(id)
            if (error) reject(new Error(`${method} : ${error.message}`))
            else resolve(result)
        })
        socket.send(JSON.stringify({ id, method, params }))
    })
    await send('Runtime.enable')
    return send
}

async function drive(url, send, own) {
    const dispatchTouch = (type, points) => send('Input.dispatchTouchEvent', { type, touchPoints: points })
    const phone = {
        backupDialog: 'Sauvegarde automatique',
        async open() {
            const { errorText } = await send('Page.navigate', { url })
            if (errorText) throw new Error(errorText)
            await sleep(1000)
        },
        async evaluate(code) {
            const { result, exceptionDetails } = await send('Runtime.evaluate', {
                expression: `(async () => {${code}})()`, awaitPromise: true, returnByValue: true,
            })
            if (exceptionDetails) throw new Error(exceptionDetails.exception?.description ?? exceptionDetails.text)
            return result.value
        },
        readScreen: () => phone.evaluate(READ_SCREEN),
        async tap(x, y) {
            await dispatchTouch('touchStart', [{ x, y }])
            await sleep(80)
            await dispatchTouch('touchEnd', [])
        },
        type: (text) => send('Input.insertText', { text }),
        async scroll(dy, { width, height }) {
            const x = width / 2
            await dispatchTouch('touchStart', [{ x, y: height / 2 + dy / 2 }])
            for (let i = 1; i <= 10; i++) {
                await dispatchTouch('touchMove', [{ x, y: height / 2 + dy / 2 - (dy * i) / 10 }])
                await sleep(30)
            }
            await sleep(200)
            await dispatchTouch('touchEnd', [])
        },
        ...own,
    }
    await phone.open()
    return phone
}
