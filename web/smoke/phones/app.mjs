// L'appli Android installée sur l'émulateur, pilotée par adb : l'écran est lu par uiautomator, comme TalkBack le lirait.
import { execFileSync } from 'node:child_process'
import { writeFileSync } from 'node:fs'

const APP = 'com.leclaude.skyjobar'
const adb = (...args) => execFileSync('adb', args, { encoding: 'utf8', maxBuffer: 1 << 26, timeout: 60000 })
const shell = (command) => adb('shell', command)
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const decode = (t) => t.replace(/&quot;/g, '"').replace(/&apos;/g, '\'').replace(/&lt;/g, '<').replace(/&gt;/g, '>')
    .replace(/&#(\d+);/g, (_, n) => String.fromCodePoint(n)).replace(/&amp;/g, '&')

const ROLES = { Button: 'button', EditText: 'textbox', CheckBox: 'checkbox', RadioButton: 'radio' }

// Éléments de l'écran ; un bouton Compose contient son texte dans un enfant : il en prend le nom.
export function parseTree(xml) {
    const elements = []
    const stack = []
    for (const [, closing, attributes, empty] of xml.matchAll(/<(\/?)node([^>]*?)(\/?)>/g)) {
        if (closing) {
            stack.pop()
            continue
        }
        const a = Object.fromEntries([...attributes.matchAll(/([\w-]+)="([^"]*)"/g)].map(([, n, v]) => [n, decode(v)]))
        const [x1, y1, x2, y2] = (a.bounds?.match(/-?\d+/g) ?? [0, 0, 0, 0]).map(Number)
        const text = a['content-desc'] || a.text || ''
        let role = ROLES[a.class?.split('.').pop()] ?? ''
        if (!role && a.clickable === 'true') role = 'button'
        const e = { text, role, disabled: a.enabled === 'false', x: (x1 + x2) / 2, y: (y1 + y2) / 2 }
        if (text) {
            const parent = stack.findLast((p) => p.role && !p.text)
            if (parent && !role) parent.text = text
        }
        elements.push(e)
        if (!empty) stack.push(e)
    }
    return elements.filter((e) => e.text)
}

export async function openApp() {
    shell(`pm clear ${APP}`)
    const [width, height] = shell('wm size').match(/(\d+)x(\d+)/).slice(1).map(Number)
    const phone = {
        backupDialog: 'Sauvegarde automatique',
        visibleOnly: true,
        async open() {
            shell(`am force-stop ${APP}`)
            shell(`monkey -p ${APP} -c android.intent.category.LAUNCHER 1`)
            await sleep(2000)
        },
        async readScreen() {
            // uiautomator renonce tant que l'écran bouge : on recommence.
            for (let i = 0; i < 10; i++) {
                const xml = shell('rm -f /sdcard/screen.xml; uiautomator dump /sdcard/screen.xml > /dev/null 2>&1; cat /sdcard/screen.xml 2> /dev/null || true')
                if (xml.includes('<node')) return { elements: parseTree(xml), width, height }
                await sleep(500)
            }
            throw new Error('écran illisible par uiautomator')
        },
        tap: async (x, y) => shell(`input tap ${Math.round(x)} ${Math.round(y)}`),
        // « input text » ne connaît que l'ASCII : pas d'accent dans les textes saisis par le scénario.
        type: async (text) => shell(`input text '${text}'`),
        scroll: async (dy) => shell(`input swipe ${width / 2} ${height / 2} ${width / 2} ${height / 2 - Math.sign(dy) * height / 4} 300`),
        async hideKeyboard() {
            if (/mInputShown=true/.test(shell('dumpsys input_method'))) shell('input keyevent KEYCODE_BACK')
            await sleep(500)
        },
        // Le vrai sélecteur de fichiers d'Android, puis le fichier réellement écrit.
        async saveBackup(tap) {
            await tap('Choisir le fichier', { role: 'button' })
            await phone.hideKeyboard()
            await tap(/^(enregistrer|save)$/i, { role: 'button' })
            for (let i = 0; i < 20; i++) {
                await sleep(1000)
                if (shell('cat /sdcard/Download/skyjobar* 2> /dev/null || true').includes('Alice')) return
            }
            throw new Error(`fichier de sauvegarde absent ou incomplet : ${shell('ls -la /sdcard/Download')}`)
        },
        async screenshot(name) {
            writeFileSync(`app-${name}.png`, execFileSync('adb', ['exec-out', 'screencap', '-p'], { maxBuffer: 1 << 26 }))
        },
        async close() {},
    }
    await phone.open()
    return phone
}
