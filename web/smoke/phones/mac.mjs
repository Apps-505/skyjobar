// Safari du Mac, sans simulateur : une version plus récente que celle de l'iPhone simulé. Voir l'ADR 0006.
// L'écran du Mac virtuel n'affiche pas les dessins WebGL : l'image est lue dans la zone de dessin de l'appli.
import { writeFileSync } from 'node:fs'
import { crc32, deflateSync } from 'node:zlib'
import { openSafari } from './iphone.mjs'

// À ajouter à la page : sans ce réglage, le navigateur efface le dessin avant qu'on puisse le lire.
export const KEEP_DRAWING = `<script>{
    const getContext = HTMLCanvasElement.prototype.getContext
    HTMLCanvasElement.prototype.getContext = function (type, options) {
        return getContext.call(this, type, type.startsWith('webgl') ? { ...options, preserveDrawingBuffer: true } : options)
    }
}</script>`

// Points de la première zone de dessin, ligne du haut d'abord (WebGL commence par le bas).
const READ_DRAWING = `
    const find = (root) => {
        for (const e of root.querySelectorAll('*')) {
            const canvas = e.tagName === 'CANVAS' ? e : e.shadowRoot && find(e.shadowRoot)
            if (canvas) return canvas
        }
    }
    const gl = find(document)?.getContext('webgl2')
    if (!gl) return null
    const width = gl.drawingBufferWidth, height = gl.drawingBufferHeight
    // Réglages de Compose remis en place après la lecture.
    const framebuffer = gl.getParameter(gl.READ_FRAMEBUFFER_BINDING), buffer = gl.getParameter(gl.PIXEL_PACK_BUFFER_BINDING)
    gl.bindFramebuffer(gl.READ_FRAMEBUFFER, null)
    gl.bindBuffer(gl.PIXEL_PACK_BUFFER, null)
    const points = new Uint8Array(width * height * 4)
    gl.readPixels(0, 0, width, height, gl.RGBA, gl.UNSIGNED_BYTE, points)
    gl.bindFramebuffer(gl.READ_FRAMEBUFFER, framebuffer)
    gl.bindBuffer(gl.PIXEL_PACK_BUFFER, buffer)
    let rgb = ''
    for (let y = height - 1; y >= 0; y--) {
        for (let i = y * width * 4; i < (y + 1) * width * 4; i += 4) rgb += String.fromCharCode(points[i], points[i + 1], points[i + 2])
    }
    return { width, height, rgb: btoa(rgb) }`

// Un écran de l'appli compte des centaines de couleurs (lissage des textes) ; un écran vide, une seule.
const MIN_COLORS = 50

function countColors(rgb) {
    const colors = new Set()
    for (let i = 0; i < rgb.length; i += 3) colors.add(rgb.readUIntBE(i, 3))
    return colors.size
}

function png(width, height, rgb) {
    const chunk = (type, data) => {
        const body = Buffer.concat([Buffer.from(type), data])
        const size = Buffer.alloc(4)
        size.writeUInt32BE(data.length)
        const sum = Buffer.alloc(4)
        sum.writeUInt32BE(crc32(body))
        return Buffer.concat([size, body, sum])
    }
    const header = Buffer.alloc(13)
    header.writeUInt32BE(width, 0)
    header.writeUInt32BE(height, 4)
    header.set([8, 2], 8) // 8 bits par couleur, RVB
    // Chaque ligne commence par un octet de filtre, ici 0.
    const lines = Buffer.alloc(height * (width * 3 + 1))
    for (let y = 0; y < height; y++) rgb.copy(lines, y * (width * 3 + 1) + 1, y * width * 3, (y + 1) * width * 3)
    const signature = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a])
    return Buffer.concat([signature, chunk('IHDR', header), chunk('IDAT', deflateSync(lines)), chunk('IEND', Buffer.alloc(0))])
}

export const openMac = (url) => openSafari(url, { platformName: 'macOS' }, async (phone, send, actions) => {
    await send('/window/rect', { x: 0, y: 0, width: 500, height: 1000 })
    return {
        async scroll(dy, { width, height }) {
            const scroll = { type: 'scroll', duration: 0, x: Math.round(width / 2), y: Math.round(height / 2), deltaX: 0, deltaY: dy }
            await actions([{ type: 'wheel', id: 'wheel', actions: [scroll] }])
        },
        async diagnostic() {
            const pause = (ms) => new Promise((r) => setTimeout(r, ms))
            await phone.evaluate(`window.wheels = []; addEventListener('wheel', (e) => wheels.push([e.isTrusted, e.deltaY, e.deltaMode, e.clientX, e.clientY, e.composedPath()[0].tagName, e.defaultPrevented].join(' ')), { capture: true, passive: true })`)
            const report = async (name) => {
                await pause(800)
                const screen = await phone.readScreen()
                const y = screen.elements.find((e) => e.text === 'Commencer la partie')?.y
                const w = await phone.evaluate('const w = window.wheels; window.wheels = []; return JSON.stringify(w)')
                console.log(`  DIAG ${name} : y=${Math.round(y)} fenêtre=${screen.width}x${screen.height} molette=${w}`)
            }
            const wheel = (deltaY, extra = {}) => actions([{ type: 'wheel', id: 'wheel', actions: [{ type: 'scroll', duration: 0, x: 250, y: 430, deltaX: 0, deltaY, ...extra }] }])
            const move = (x, y) => actions([{ type: 'pointer', id: 'finger', parameters: { pointerType: 'mouse' }, actions: [{ type: 'pointerMove', duration: 0, x, y, origin: 'viewport' }] }])
            const synth = (deltaY) => phone.evaluate(`
                const find = (root) => { for (const e of root.querySelectorAll('*')) { const c = e.tagName === 'CANVAS' ? e : e.shadowRoot && find(e.shadowRoot); if (c) return c } }
                find(document).dispatchEvent(new WheelEvent('wheel', { deltaY: ${deltaY}, clientX: 250, clientY: 430, bubbles: true, cancelable: true, composed: true }))`)
            const attempt = async (name, action) => { await Promise.resolve().then(action).catch((e) => console.log(`  DIAG ${name} erreur ${e.message}`)); await report(name) }
            await report('départ')
            await attempt('molette 250', () => wheel(250))
            await attempt('molette 250 bis', () => wheel(250))
            await attempt('molette 250 durée 300', () => wheel(250, { duration: 300 }))
            await attempt('souris déplacée', () => move(250, 430))
            await attempt('molette 250 après souris', () => wheel(250))
            await attempt('molette 1000', () => wheel(1000))
            await attempt('molette -250', () => wheel(-250))
            await attempt('événement 250', () => synth(250))
            await attempt('événement 250 bis', () => synth(250))
            await attempt('événement -250', () => synth(-250))
            await attempt('glisser', () => actions([{ type: 'pointer', id: 'finger', parameters: { pointerType: 'mouse' }, actions: [
                { type: 'pointerMove', duration: 0, x: 250, y: 600, origin: 'viewport' }, { type: 'pointerDown', button: 0 },
                { type: 'pointerMove', duration: 300, x: 250, y: 300, origin: 'viewport' }, { type: 'pointerUp', button: 0 }] }]))
        },
        async screenshot(name) {
            let colors = 0
            for (let i = 0; i < 10 && colors < MIN_COLORS; i++) {
                await new Promise((resolve) => setTimeout(resolve, 1000))
                const drawing = await phone.evaluate(READ_DRAWING)
                if (!drawing) continue
                const rgb = Buffer.from(drawing.rgb, 'base64')
                colors = countColors(rgb)
                writeFileSync(`mac-${name}.png`, png(drawing.width, drawing.height, rgb))
            }
            console.log(`  image « ${name} » : ${colors} couleurs`)
            if (colors < MIN_COLORS) throw new Error(`écran vide : ${colors} couleur(s) dessinée(s)`)
        },
    }
}, 'mouse')
