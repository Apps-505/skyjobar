// Test de fumée de la version web, lancé par la CI sur le site produit (web/build/dist/wasmJs/productionExecutable).
// Sert le site avec les en-têtes de _headers, l'ouvre dans Chrome sans écran et vérifie :
// - aucune erreur JavaScript ni erreur dans la console ;
// - la page est isolée (nécessaire à la base SQLite) ;
// - la base skyjobar.db est créée dans l'espace de fichiers privé du site (OPFS), même si le fichier auxiliaire de SQLite
//   arrive lentement (visite à part, réseau lent simulé), et survit au rechargement ;
// - si la base ne s'ouvre pas (visite à part), un message le dit, et « Réessayer » relance l'appli ;
// - si le navigateur coupe l'affichage graphique (visite à part), la page se recharge et rouvre le même écran ;
// - le pont skyjobar-web.js est chargé, le service worker installé, tous les fichiers listés pour le hors ligne ;
// - le site se recharge sans réseau (version hors ligne), base comprise.
// Capture d'écran : smoke-screenshot.png.
import { createServer } from 'node:http'
import { readdir, readFile } from 'node:fs/promises'
import { extname, join, normalize } from 'node:path'
import { chromium } from 'playwright'

const root = process.argv[2] ?? '../build/dist/wasmJs/productionExecutable'
const port = 8123
const types = {
    '.html': 'text/html; charset=utf-8',
    '.js': 'text/javascript',
    '.mjs': 'text/javascript',
    '.wasm': 'application/wasm',
    '.css': 'text/css',
    '.json': 'application/json',
    '.ttf': 'font/ttf',
    '.xml': 'application/xml',
    '.cvr': 'application/octet-stream',
    '.png': 'image/png',
    '.svg': 'image/svg+xml',
    '.webmanifest': 'application/manifest+json',
}

// SQLite n'attend que 4 s son fichier auxiliaire : worker.js doit allonger ce délai.
let slow = false
let slowRequests = 0
let broken = false
const server = createServer(async (req, res) => {
    if (broken && req.url.includes('vfs=opfs')) {
        res.writeHead(404)
        res.end()
        return
    }
    if (slow && req.url.includes('vfs=opfs')) {
        slowRequests++
        await new Promise((resolve) => setTimeout(resolve, 6000))
    }
    const path = decodeURIComponent(new URL(req.url, 'http://localhost').pathname)
    const file = join(root, normalize(path === '/' ? '/index.html' : path))
    try {
        const body = await readFile(file)
        res.writeHead(200, {
            'Content-Type': types[extname(file)] ?? 'application/octet-stream',
            'Cross-Origin-Opener-Policy': 'same-origin',
            'Cross-Origin-Embedder-Policy': 'require-corp',
        })
        res.end(body)
    } catch {
        res.writeHead(404)
        res.end()
    }
})
console.log(`Site : ${(await readdir(root)).join(', ')}`)
await new Promise((resolve) => server.listen(port, resolve))

const problems = []
let offline = false
const browser = await chromium.launch({ channel: 'chrome' })
const context = await browser.newContext({ viewport: { width: 412, height: 915 } })
const page = await context.newPage()
page.on('pageerror', (e) => problems.push(`Erreur JavaScript : ${e.message}`))
page.on('console', (m) => {
    console.log(`[console.${m.type()}] ${m.text()}`)
    // Les ressources introuvables sont signalées avec leur adresse par l'écouteur « response ».
    if (m.type() === 'error' && !m.text().startsWith('Failed to load resource')) problems.push(`Console : ${m.text()}`)
})
page.on('response', (r) => {
    if (r.status() >= 400) problems.push(`Ressource introuvable (${r.status()}) : ${r.url()}`)
})
// Les requêtes interrompues par un rechargement (net::ERR_ABORTED) ne sont pas des erreurs.
page.on('requestfailed', (r) => {
    const error = r.failure()?.errorText ?? ''
    if (!error.includes('ERR_ABORTED')) problems.push(`Requête échouée${offline ? ' hors ligne' : ''} (${error}) : ${r.url()}`)
})

const opfsFiles = (target = page) => target.evaluate(async () => {
    const names = []
    for await (const name of (await navigator.storage.getDirectory()).keys()) names.push(name)
    return names
})

async function waitForDatabase(target = page) {
    for (let i = 0; i < 60; i++) {
        if ((await opfsFiles(target)).some((n) => n.startsWith('skyjobar.db'))) return true
        await target.waitForTimeout(500)
    }
    return false
}

// Réseau lent, dans un navigateur neuf ; sans service worker, qui fournirait le fichier depuis son cache.
async function checkSlowNetwork() {
    slow = true
    const slowContext = await browser.newContext({ serviceWorkers: 'block' })
    const slowPage = await slowContext.newPage()
    await slowPage.goto(`http://localhost:${port}/`)
    if (!(await waitForDatabase(slowPage))) problems.push('Réseau lent : base skyjobar.db absente')
    if (slowRequests === 0) problems.push('Réseau lent non simulé : fichier auxiliaire de SQLite jamais demandé')
    await slowContext.close()
    slow = false
}

// Base impossible à ouvrir : le message remplace l'appli, puis « Réessayer » recharge la page.
async function checkDatabaseError() {
    broken = true
    const errorContext = await browser.newContext({ serviceWorkers: 'block', locale: 'en-US' })
    const errorPage = await errorContext.newPage()
    await errorPage.goto(`http://localhost:${port}/`)
    // Boutons lus dans l'arbre d'accessibilité de Compose.
    const retry = errorPage.getByRole('button', { name: 'Try again' })
    const shown = await retry.waitFor({ state: 'attached', timeout: 30000 }).then(() => true, () => false)
    if (shown) {
        await errorPage.screenshot({ path: 'smoke-database-error.png' })
        const box = await retry.boundingBox()
        broken = false
        // L'appui recharge la page : attendre la nouvelle avant de la lire.
        const reloaded = errorPage.waitForEvent('load', { timeout: 15000 }).then(() => true, () => false)
        await errorPage.mouse.click(box.x + box.width / 2, box.y + box.height / 2)
        if (!(await reloaded)) problems.push('« Réessayer » ne recharge pas la page')
        if (!(await waitForDatabase(errorPage))) problems.push('« Réessayer » ne relance pas l\'appli')
    } else {
        problems.push('Base impossible à ouvrir : aucun message')
    }
    broken = false
    await errorContext.close()
}

// Affichage graphique coupé par le navigateur (fréquent sur iPhone) : sans rechargement, l'écran resterait blanc.
async function checkDisplayLost() {
    const lostContext = await browser.newContext({ serviceWorkers: 'block', locale: 'en-US' })
    const lostPage = await lostContext.newPage()
    await lostPage.addInitScript(() => {
        const getContext = HTMLCanvasElement.prototype.getContext
        window.displays = new Set()
        HTMLCanvasElement.prototype.getContext = function (type, ...options) {
            const display = getContext.call(this, type, ...options)
            if (type.startsWith('webgl') && display) window.displays.add(display)
            return display
        }
    })
    await lostPage.goto(`http://localhost:${port}/#joueurs`)
    const shown = (name) => lostPage.getByRole('tab', { name, selected: true })
        .waitFor({ state: 'attached', timeout: 30000 }).then(() => true, () => false)
    if (!(await shown('Players'))) problems.push('Adresse #joueurs : écran des joueurs absent')
    // Première coupure juste après un changement d'écran : c'est le nouvel écran qui doit revenir.
    const tab = await lostPage.getByRole('tab', { name: 'History' }).boundingBox()
    await lostPage.mouse.click(tab.x + tab.width / 2, tab.y + tab.height / 2)
    // Deux fois : la seconde coupure, trop proche, attend avant de recharger.
    for (const attempt of [1, 2]) {
        const reloaded = lostPage.waitForEvent('load', { timeout: 20000 }).then(() => true, () => false)
        await lostPage.evaluate(() => window.displays.forEach((d) => d.getExtension('WEBGL_lose_context').loseContext()))
        if (!(await reloaded)) problems.push(`Affichage coupé (${attempt}) : page non rechargée`)
        if (!(await shown('History'))) problems.push(`Affichage coupé (${attempt}) : écran de l'historique non rouvert`)
    }
    await lostContext.close()
}

try {
    await checkSlowNetwork()
    await checkDatabaseError()
    await checkDisplayLost()
    await page.goto(`http://localhost:${port}/`)
    if (!(await page.evaluate(() => crossOriginIsolated))) problems.push('Page non isolée (en-têtes COOP/COEP)')
    if (!(await waitForDatabase())) problems.push('Base skyjobar.db absente de l\'OPFS')
    console.log(`OPFS : ${(await opfsFiles()).join(', ')}`)
    await page.waitForTimeout(3000)
    await page.screenshot({ path: 'smoke-screenshot.png' })

    await page.reload()
    await page.waitForTimeout(5000)
    if (!(await waitForDatabase())) problems.push('Base skyjobar.db perdue après rechargement')
    console.log(`Adresse après chargement : ${page.url()}`)

    // Version hors ligne : service worker actif et fichiers en cache.
    if (!(await page.evaluate(() => typeof window.skyjobarWeb === 'object'))) problems.push('Pont skyjobar-web.js absent')
    const files = JSON.parse(await readFile(join(root, 'offline-files.json'), 'utf8'))
    if (!files.includes('index.html') || !files.some((f) => f.endsWith('.wasm')) || !files.some((f) => f.includes('icon_'))) {
        problems.push(`Liste hors ligne incomplète (${files.length} fichiers)`)
    }
    if ((await readFile(join(root, 'sw.js'), 'utf8')).includes('__SKYJOBAR_VERSION__')) problems.push('sw.js sans version')
    const active = await page.evaluate(async () => {
        const registration = await navigator.serviceWorker.ready
        return registration.active?.state
    })
    console.log(`Service worker : ${active}`)
    const cached = await page.evaluate(async () => {
        const keys = await caches.keys()
        const cache = await caches.open(keys.find((k) => k.startsWith('skyjobar-')))
        return (await cache.keys()).length
    })
    console.log(`Fichiers en cache : ${cached} / ${files.length}`)
    if (cached < files.length) problems.push(`Cache incomplet : ${cached} / ${files.length}`)

    offline = true
    await context.setOffline(true)
    await page.reload()
    await page.waitForTimeout(5000)
    if (!(await page.evaluate(() => crossOriginIsolated))) problems.push('Hors ligne : page non isolée')
    if (!(await waitForDatabase())) problems.push('Hors ligne : base skyjobar.db inaccessible')
    await page.screenshot({ path: 'smoke-offline.png' })
} finally {
    await browser.close()
    server.close()
}

if (problems.length) {
    console.error(`\n${problems.length} problème(s) :\n- ${problems.join('\n- ')}`)
    process.exit(1)
}
console.log('\nVersion web : OK')
