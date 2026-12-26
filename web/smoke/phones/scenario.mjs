// Scénario joué sur chaque téléphone simulé : une partie complète, puis rechargement et perte du réseau.
// Compose dessine dans un canvas, mais décrit l'écran dans un arbre d'accessibilité (textes, rôles, positions) :
// on y lit ce qui est affiché, et on appuie à l'endroit indiqué, comme un doigt.
// « phone » (iphone.mjs, mac.mjs, chrome.mjs, app.mjs) : open, readScreen, tap, type, scroll, screenshot, close,
// et ce qui est propre au web : evaluate (code exécuté dans la page).

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

// Éléments affichés, du plus profond au plus englobant ; exécuté dans la page.
export const READ_SCREEN = `
    const found = []
    const walk = (node) => {
        for (const e of node.children) {
            const text = e.getAttribute('aria-label') || [...e.childNodes].filter((n) => n.nodeType === 3).map((n) => n.data).join('').trim()
            const r = e.getBoundingClientRect()
            if (text && r.width > 0 && r.height > 0) {
                found.push({ text, role: e.getAttribute('role') || '', disabled: e.getAttribute('aria-disabled') === 'true',
                    x: r.x + r.width / 2, y: r.y + r.height / 2 })
            }
            if (e.shadowRoot) walk(e.shadowRoot)
            walk(e)
        }
    }
    if (document.body) walk(document.body)
    return { elements: found, height: innerHeight, width: innerWidth }`

const COLLECT_ERRORS = `
    if (window.scenarioErrors) return
    window.scenarioErrors = []
    addEventListener('error', (e) => window.scenarioErrors.push(e.message + ' ' + String(e.error?.stack).slice(0, 300)))`

export async function play(phone, server) {
    // Pendant un chargement, la page peut disparaître en pleine lecture : on relit.
    const readScreen = async (attempts = 5) => {
        try {
            return await phone.readScreen()
        } catch (error) {
            if (attempts <= 1) throw error
            await sleep(1000)
            // Simulateur muet : une seule relecture, chacune prend deux minutes.
            return readScreen(error.simulator ? 1 : attempts - 1)
        }
    }
    const step = async (name, action) => {
        const startedAt = Date.now()
        try {
            // Relu dans la page en cas d'échec.
            await phone.evaluate?.(COLLECT_ERRORS).catch(() => {})
            await action()
            console.log(`✓ ${name} (${((Date.now() - startedAt) / 1000).toFixed(1)} s)`)
        } catch (error) {
            const screen = await readScreen().catch(() => null)
            console.log(`Erreurs : ${await phone.evaluate?.('return JSON.stringify(window.scenarioErrors)').catch(String)}`)
            console.log(`Écran : ${screen?.elements.map((e) => `[${e.role}] ${e.text}`).join(' | ')}`)
            await phone.screenshot('echec').catch(() => {})
            throw Object.assign(new Error(`${name} : ${error.message}`), { simulator: error.simulator })
        }
    }

    // Le navigateur peut couper l'affichage : l'appli recharge alors la page, et la saisie non validée est perdue.
    // Comme un joueur, on reprend l'action, trois essais au plus ; toute autre erreur reste un échec.
    // [action] reçoit true quand elle reprend : l'écran rouvert dépend du moment de la coupure.
    let watchReload = false
    const pageReloaded = () => phone.evaluate('return !window.scenarioErrors')
    async function redoAfterReload(action, attempt = 1) {
        if (!phone.evaluate) return action(false)
        await phone.evaluate(COLLECT_ERRORS)
        watchReload = true
        try {
            return await action(attempt > 1)
        } catch (error) {
            watchReload = false
            await see(/./) // la nouvelle page est affichée
            if (attempt >= 3 || !(await pageReloaded())) throw error
            console.log('Page rechargée pendant la saisie : on recommence')
        } finally {
            watchReload = false
        }
        return redoAfterReload(action, attempt + 1)
    }

    // Attend qu'un élément soit affiché ; l'écran défile s'il est plus bas.
    // Délai long : sur un simulateur lent, un rechargement de la page prend plus d'une minute.
    async function see(text, { role, notRole, timeout = 90000 } = {}) {
        const matches = text instanceof RegExp ? (t) => text.test(t) : (t) => t === text
        const deadline = Date.now() + timeout
        while (Date.now() < deadline) {
            if (watchReload && (await pageReloaded().catch(() => false))) throw new Error('page rechargée')
            const screen = await readScreen()
            const candidates = screen.elements.filter((e) => matches(e.text) && (!role || e.role === role) && (!notRole || e.role !== notRole))
            if (candidates[0]) return { ...candidates[0], screen }
            await sleep(300)
        }
        throw new Error(`« ${text} » absent de l'écran`)
    }
    // L'appli Android ne décrit que la partie visible de l'écran : on fait défiler jusqu'à l'élément.
    async function find(text, options) {
        for (let i = 0; phone.visibleOnly && i < 6; i++) {
            const e = await see(text, { ...options, timeout: 3000 }).catch(() => null)
            if (e) return e
            await phone.scroll(250, await readScreen())
            await sleep(500)
        }
        return see(text, options)
    }
    async function tap(text, options) {
        let e = await find(text, options)
        // « Nouvelle partie » est long : à la souris, il faut plus de six défilements.
        for (let i = 0; i < 20 && (e.y < 70 || e.y > e.screen.height - 40); i++) {
            await phone.scroll(e.y > e.screen.height / 2 ? 250 : -250, e.screen)
            await sleep(500)
            e = await see(text, options)
        }
        // Un bouton peut rester inactif le temps que la saisie soit prise en compte.
        for (let i = 0; i < 10 && e.disabled; i++) {
            await sleep(300)
            e = await see(text, options)
        }
        if (e.disabled) throw new Error(`« ${text} » est inactif`)
        await phone.tap(e.x, e.y)
        await sleep(500)
    }
    // Un simulateur peut mettre plusieurs secondes à réagir.
    async function gone(text, timeout = 40000) {
        const deadline = Date.now() + timeout
        while ((await readScreen()).elements.some((e) => e.text === text)) {
            if (Date.now() > deadline) throw new Error(`« ${text} » est resté à l'écran`)
            await sleep(300)
        }
    }
    const isShown = (text) => see(text, { timeout: 1500 }).then(() => true, () => false)

    await step('L\'appli démarre et la base est prête', async () => {
        await see('Nouvelle partie', { timeout: 60000 })
        await phone.screenshot('1-accueil')
        if (!phone.evaluate) return // appli Android : pas de page web à contrôler
        if (!(await phone.evaluate('return crossOriginIsolated'))) throw new Error('page non isolée (COOP/COEP)')
        // La base se crée juste après le premier affichage.
        const databaseExists = () => phone.evaluate(`
            const names = []
            for await (const name of (await navigator.storage.getDirectory()).keys()) names.push(name)
            return names.some((n) => n.startsWith('skyjobar.db'))`)
        const deadline = Date.now() + 60000
        while (!(await databaseExists())) {
            if (Date.now() > deadline) throw new Error('base skyjobar.db absente')
            await sleep(1000)
        }
    })

    await step('« Commencer sans » et message de stockage', async () => {
        await tap('Commencer sans', { role: 'button' })
        await gone('Restaurer une sauvegarde ?')
        if (await isShown('Pensez à sauvegarder régulièrement')) {
            await tap('OK', { role: 'button' })
            await gone('Pensez à sauvegarder régulièrement')
        }
    })

    await step('Création d\'une partie à trois joueurs', async () => {
        await tap('Nouvelle partie', { role: 'button' })
        for (const name of ['Alice', 'Bruno', 'Clara']) {
            await tap('Nouveau joueur')
            await tap('Nom')
            await phone.type(name)
            await tap('Ajouter', { role: 'button' })
            await see(name)
        }
        await phone.screenshot('2-nouvelle-partie')
        await phone.diagnostic?.()
        await tap('Commencer la partie', { role: 'button' })
    })

    await step('Une manche saisie au clavier', () => redoAfterReload(async (again) => {
        const start = 'Saisir la manche 1'
        const next = 'Saisir la manche 2'
        const shown = again ? (await see(new RegExp(`^(${start}|Valider la manche|${next})$`), { role: 'button' })).text : start
        if (shown === next) return // manche déjà enregistrée
        if (shown === start) await tap(start, { role: 'button' })
        for (const [name, points] of [['Alice', '20'], ['Bruno', '12'], ['Clara', '4']]) {
            await tap(name, { role: 'textbox' })
            await phone.type(points)
        }
        await phone.hideKeyboard?.()
        await tap('Clara', { notRole: 'textbox' })
        // Clara ferme avec le plus petit score : Coup double, 4 − 5.
        await see(/Coup double/)
        await phone.screenshot('3-saisie')
        await tap('Valider la manche', { role: 'button' })
        await find(next)
    }))

    if (phone.evaluate) {
        // Avant tout rechargement : sur iPhone simulé, Safari met jusqu'à 3 min à lancer l'installation, et recharger
        // la page pendant cette attente la bloque pour de bon.
        await step('La version hors ligne est prête', async () => {
            const deadline = Date.now() + 240000
            while (!(await phone.evaluate(`
                const registration = await navigator.serviceWorker.getRegistration()
                return !!registration?.active && !!navigator.serviceWorker.controller`))) {
                if (Date.now() > deadline) {
                    const state = await phone.evaluate(`
                        if (!navigator.serviceWorker) return 'service worker indisponible'
                        const registration = await navigator.serviceWorker.getRegistration()
                        const files = []
                        for (const key of await caches.keys()) files.push(key + ' : ' + (await (await caches.open(key)).keys()).length)
                        const states = ['installing', 'waiting', 'active'].map((k) => k + '=' + registration?.[k]?.state)
                        return JSON.stringify({ states, controller: !!navigator.serviceWorker.controller, files })`)
                    throw new Error(`version hors ligne non installée ${state}`)
                }
                await sleep(1000)
            }
        })
        await step('Recharger la page garde l\'écran ouvert', async () => {
            await phone.evaluate('window.beforeReload = true; setTimeout(() => location.reload(), 200)')
            // Attendre la nouvelle page : un téléphone lent affiche encore l'ancienne pendant quelques secondes.
            const deadline = Date.now() + 90000
            while (await phone.evaluate('return window.beforeReload === true').catch(() => true)) {
                if (Date.now() > deadline) throw new Error('page non rechargée')
                await sleep(500)
            }
            await see('Saisir la manche 2', { timeout: 60000 })
        })
    }

    await step('Fin de partie et sauvegarde proposée', async () => {
        await tap('Terminer la partie maintenant')
        await tap('Terminer', { role: 'button' })
        await see(phone.backupDialog)
        await phone.screenshot('4-sauvegarde')
        await phone.saveBackup?.(tap)
        if (await isShown('Plus tard')) await tap('Plus tard', { role: 'button' })
        await see(/Clara gagne/)
    })

    const gameIsKept = async () => {
        await find(/Clara/, { timeout: 60000 })
        if (await isShown('Restaurer une sauvegarde ?')) throw new Error('l\'appli se croit vide')
    }
    await step('La partie est toujours là après un redémarrage', async () => {
        await phone.open()
        await gameIsKept()
    })

    if (!phone.evaluate) return
    await step('L\'appli marche sans réseau', async () => {
        await server.stop()
        await phone.open()
        await gameIsKept()
        await phone.screenshot('5-hors-ligne')
    })
}
