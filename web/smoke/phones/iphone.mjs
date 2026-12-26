// Safari dans le simulateur d'iPhone d'Apple, piloté par safaridriver (fourni avec macOS, protocole WebDriver).
// openSafari sert aussi à Safari sur Mac (mac.mjs).
// Le simulateur partage le réseau du Mac : http://localhost y est le site servi par run.mjs.
import { execFileSync, spawn } from 'node:child_process'
import { READ_SCREEN } from './scenario.mjs'

let port = 4444

// Un premier chargement a déjà dépassé une minute sur un simulateur chargé.
const PAGE_LOAD = 180000

// Panne du simulateur, et non de l'appli : run.mjs rejoue alors la partie.
const simulatorError = (message) => Object.assign(new Error(message), { simulator: true })

async function request(method, path, body, timeout = 120000) {
    let response
    try {
        response = await fetch(`http://localhost:${port}${path}`, { method, body: body && JSON.stringify(body), signal: AbortSignal.timeout(timeout) })
    } catch (error) {
        // Sans réponse, ou pilote arrêté.
        throw simulatorError(`Safari ne répond pas (${method} ${path.split('/').slice(3).join('/')} : ${error.cause?.code ?? error.name})`)
    }
    const { value } = await response.json()
    if (value?.error) {
        const message = `${value.error} : ${value.message}`.slice(0, 500)
        // « timeout » : page non chargée ; « script timeout », qui peut venir de l'appli, reste un échec.
        throw ['timeout', 'session not created'].includes(value.error) ? simulatorError(message) : new Error(message)
    }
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
async function openSession(capabilities, attempts = 3) {
    try {
        return await request('POST', '/session', { capabilities: { alwaysMatch: { browserName: 'safari', ...capabilities } } })
    } catch (error) {
        console.log(error.message)
        if (attempts <= 1) throw error
        await new Promise((resolve) => setTimeout(resolve, 10000))
        return openSession(capabilities, attempts - 1)
    }
}

// Un seul pilote pour tous les essais : safaridriver met longtemps à redémarrer et s'arrête parfois à peine lancé.
let driver
process.once('exit', () => driver?.kill())
async function startDriver() {
    for (let i = 0; i < 120; i++) {
        if (!driver || driver.exitCode !== null || driver.signalCode !== null) {
            if (driver) console.log(`safaridriver arrêté (${driver.exitCode ?? driver.signalCode}) : on le relance`)
            driver = spawn('safaridriver', ['-p', String(port)], { stdio: 'inherit' })
        }
        if (await request('GET', '/status', undefined, 10000).then((s) => s.ready, () => false)) return
        await new Promise((resolve) => setTimeout(resolve, 1000))
    }
    throw simulatorError('safaridriver ne répond pas')
}
// Pilote bloqué : le suivant prend un autre port, le premier pouvant rester occupé.
function dropDriver() {
    driver?.kill('SIGKILL')
    driver = undefined
    port++
}

export function openIphone(url) {
    const udid = simulator()
    return openSafari(url, { platformName: 'iOS', 'safari:useSimulator': true, 'safari:deviceUDID': udid }, () => ({
        startOnly: true,
        // Tout l'écran du téléphone, clavier et fenêtres de Safari compris.
        async screenshot(name) {
            execFileSync('xcrun', ['simctl', 'io', udid, 'screenshot', `iphone-${name}.png`], { stdio: 'ignore' })
        },
    }))
}

// [adapt] reçoit le téléphone et l'envoi d'ordres à Safari ; il renvoie les fonctions propres à l'appareil.
export async function openSafari(url, device, adapt, pointerType = 'touch') {
    await startDriver()
    const { sessionId, capabilities } = await openSession(device)
    console.log(`Safari ${capabilities.browserVersion}, ${capabilities.platformName} ${capabilities['safari:platformVersion'] ?? ''}`)
    const session = `/session/${sessionId}`
    await request('POST', `${session}/timeouts`, { script: 30000, pageLoad: PAGE_LOAD })
    const actions = (list) => request('POST', `${session}/actions`, { actions: list })
    const touch = (steps) => actions([{ type: 'pointer', id: 'finger', parameters: { pointerType }, actions: steps }])
    // Safari ne transmet la fin d'un geste qu'à l'ordre suivant : on la demande.
    const release = () => request('DELETE', `${session}/actions`)
    const point = (x, y, duration = 0) => ({ type: 'pointerMove', duration, x: Math.round(x), y: Math.round(y), origin: 'viewport' })

    const phone = {
        backupDialog: 'Enregistrer une sauvegarde ?',
        open: () => request('POST', `${session}/url`, { url }, PAGE_LOAD + 30000),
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
        async close() {
            await request('DELETE', session, undefined, 30000).catch(dropDriver)
        },
    }
    try {
        Object.assign(phone, await adapt(phone, (path, body) => request('POST', `${session}${path}`, body)))
        await phone.open()
    } catch (error) {
        await phone.close() // une seule session à la fois
        throw error
    }
    return phone
}
