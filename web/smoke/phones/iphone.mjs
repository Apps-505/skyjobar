// Safari dans le simulateur d'iPhone d'Apple, piloté par safaridriver (fourni avec macOS, protocole WebDriver).
// Le simulateur partage le réseau du Mac : http://localhost y est le site servi par run.mjs.
import { execFileSync, spawn } from 'node:child_process'
import { READ_SCREEN } from './scenario.mjs'

const PORT = 4444

async function request(method, path, body) {
    const response = await fetch(`http://localhost:${PORT}${path}`, { method, body: body && JSON.stringify(body), signal: AbortSignal.timeout(120000) })
    const { value } = await response.json()
    if (value?.error) throw new Error(`${value.error} : ${value.message}`.slice(0, 500))
    return value
}

// Le simulateur à utiliser : UDID, sinon le premier iPhone déjà démarré.
function simulator() {
    if (process.env.UDID) return process.env.UDID
    const { devices } = JSON.parse(execFileSync('xcrun', ['simctl', 'list', 'devices', 'booted', '--json'], { encoding: 'utf8' }))
    const device = Object.values(devices).flat().find((d) => d.name.startsWith('iPhone'))
    if (!device) throw new Error('aucun simulateur d\'iPhone démarré')
    return device.udid
}

// Sur un simulateur neuf, le premier lancement de Safari peut dépasser le délai du pilote : trois essais.
async function openSession(udid, attempts = 3) {
    try {
        return await request('POST', '/session', {
            capabilities: {
                alwaysMatch: { browserName: 'safari', platformName: 'iOS', 'safari:useSimulator': true, 'safari:deviceUDID': udid },
            },
        })
    } catch (error) {
        console.log(error.message)
        if (attempts <= 1) throw error
        await new Promise((resolve) => setTimeout(resolve, 10000))
        return openSession(udid, attempts - 1)
    }
}

export async function openIphone(url) {
    const udid = simulator()
    const driver = spawn('safaridriver', ['-p', String(PORT)], { stdio: 'inherit' })
    // Le pilote met parfois plusieurs secondes à répondre.
    for (let i = 0; i < 60; i++) {
        if (await request('GET', '/status').then((s) => s.ready, () => false)) break
        await new Promise((resolve) => setTimeout(resolve, 1000))
    }
    const { sessionId, capabilities } = await openSession(udid)
    console.log(`Safari ${capabilities.browserVersion}, iOS ${capabilities['safari:platformVersion'] ?? ''}`)
    const session = `/session/${sessionId}`
    await request('POST', `${session}/timeouts`, { script: 30000, pageLoad: 60000 })
    const actions = (list) => request('POST', `${session}/actions`, { actions: list })
    const touch = (steps) => actions([{ type: 'pointer', id: 'finger', parameters: { pointerType: 'touch' }, actions: steps }])
    // Safari ne transmet la fin d'un geste qu'à l'ordre suivant : on la demande.
    const release = () => request('DELETE', `${session}/actions`)
    const point = (x, y, duration = 0) => ({ type: 'pointerMove', duration, x: Math.round(x), y: Math.round(y), origin: 'viewport' })

    const phone = {
        backupDialog: 'Enregistrer une sauvegarde ?',
        open: () => request('POST', `${session}/url`, { url }),
        async evaluate(code) {
            const r = await request('POST', `${session}/execute/async`, {
                script: `const done = arguments[arguments.length - 1];
                    (async () => {${code}})().then((v) => done({ v }), (e) => done({ e: String(e) }))`,
                args: [],
            })
            if (r.e) throw new Error(r.e)
            return r.v
        },
        readScreen: () => phone.evaluate(READ_SCREEN),
        async tap(x, y) {
            await touch([point(x, y), { type: 'pointerDown', button: 0 }, { type: 'pause', duration: 80 }, { type: 'pointerUp', button: 0 }])
            await release()
        },
        // Comme le clavier de l'iPhone : le texte est inséré dans le champ actif, sans passer par des touches.
        async type(text) {
            await new Promise((resolve) => setTimeout(resolve, 500))
            const inserted = await phone.evaluate(`return document.execCommand('insertText', false, ${JSON.stringify(text)})`)
            if (!inserted) throw new Error('aucun champ de saisie actif')
        },
        async scroll(dy, { width, height }) {
            await touch([
                point(width / 2, height / 2 + dy / 2),
                { type: 'pointerDown', button: 0 },
                point(width / 2, height / 2 - dy / 2, 300),
                { type: 'pause', duration: 200 },
                { type: 'pointerUp', button: 0 },
            ])
            await release()
        },
        // Tout l'écran du téléphone, clavier et fenêtres de Safari compris.
        async screenshot(name) {
            execFileSync('xcrun', ['simctl', 'io', udid, 'screenshot', `iphone-${name}.png`], { stdio: 'ignore' })
        },
        async close() {
            await request('DELETE', session).catch(() => {})
            driver.kill()
        },
    }
    await phone.open()
    return phone
}
