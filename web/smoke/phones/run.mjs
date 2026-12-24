// Usage : node run.mjs iphone|chrome|app|local [dossier du site]
// local : sans téléphone, avec Chrome réglé comme un téléphone (rapide, pour mettre au point le scénario).
import { start } from './server.mjs'
import { play } from './scenario.mjs'

const [target, root = '../../build/dist/wasmJs/productionExecutable'] = process.argv.slice(2)
const port = 8123
const url = `http://localhost:${port}/`
// Un simulateur bloqué ne doit pas retenir la CI jusqu'à sa limite, qui effacerait le journal.
setTimeout(() => {
    console.error(`::error::${target} : essai abandonné après 10 minutes`)
    process.exit(1)
}, 600000).unref()

const server = await start(root, port)
let phone
try {
    if (target === 'iphone') phone = await (await import('./iphone.mjs')).openIphone(url)
    else if (target === 'app') phone = await (await import('./app.mjs')).openApp()
    else phone = await (await import('./chrome.mjs'))[target === 'local' ? 'openLocalChrome' : 'openChrome'](url)
    await play(phone, server)
    console.log(`\n${target} : OK`)
} catch (error) {
    console.error(`::error::${target} : ${error.message} ${error.cause ?? ''}`)
    process.exitCode = 1
} finally {
    await phone?.close().catch(() => {})
    await server.stop().catch(() => {})
}
process.exit()
