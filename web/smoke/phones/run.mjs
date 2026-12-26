// Usage : node run.mjs iphone|mac|chrome|app|local [dossier du site]
// local : sans téléphone, avec Chrome réglé comme un téléphone (rapide, pour mettre au point le scénario).
import { appendFileSync, readdirSync, renameSync } from 'node:fs'
import { start } from './server.mjs'
import { play } from './scenario.mjs'

const [target, root = '../../build/dist/wasmJs/productionExecutable'] = process.argv.slice(2)
const PORT = 8123
const ATTEMPTS = 2

async function run(port) {
    const url = `http://localhost:${port}/`
    // Un simulateur bloqué ne doit pas retenir la CI jusqu'à sa limite, qui effacerait le journal.
    const watchdog = setTimeout(() => {
        console.error(`::error::${target} : essai abandonné après 12 minutes`)
        process.exit(1)
    }, 720000)
    const mac = target === 'mac' && (await import('./mac.mjs'))
    const server = await start(root, port, mac ? mac.KEEP_DRAWING : '')
    let phone
    try {
        if (target === 'iphone') phone = await (await import('./iphone.mjs')).openIphone(url)
        else if (mac) phone = await mac.openMac(url)
        else if (target === 'app') phone = await (await import('./app.mjs')).openApp()
        else phone = await (await import('./chrome.mjs'))[target === 'local' ? 'openLocalChrome' : 'openChrome'](url)
        await play(phone, server)
    } finally {
        await phone?.close().catch(() => {})
        await server.stop().catch(() => {})
        clearTimeout(watchdog)
    }
}

// Seule une panne du simulateur donne droit à un second essai ; une erreur de l'appli est un échec immédiat.
for (let attempt = 1; attempt <= ATTEMPTS; attempt++) {
    try {
        // Autre port, donc autre site pour le navigateur : le second essai part sans données.
        await run(PORT + attempt - 1)
        console.log(`\n${target} : OK`)
        break
    } catch (error) {
        const message = `${target} : ${error.message} ${error.cause ?? ''}`
        if (!error.simulator || attempt === ATTEMPTS) {
            console.error(`::error::${message}`)
            process.exitCode = 1
            break
        }
        const warning = `${message} : panne du simulateur, partie rejouée. Lire cet échec avant de conclure.`
        console.log(`::warning::${warning}`)
        if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, `⚠️ ${warning}\n`)
        // Captures du premier essai gardées à part.
        for (const file of readdirSync('.')) if (file.startsWith(`${target}-`) && file.endsWith('.png')) renameSync(file, `essai-1-${file}`)
    }
}
process.exit()
