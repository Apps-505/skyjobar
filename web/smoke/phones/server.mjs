// Sert le site compilé avec les en-têtes de _headers nécessaires à la base SQLite. L'arrêter simule la perte du réseau.
import { createServer } from 'node:http'
import { readFile } from 'node:fs/promises'
import { extname, join, normalize } from 'node:path'

const TYPES = {
    '.html': 'text/html; charset=utf-8',
    '.js': 'text/javascript',
    '.mjs': 'text/javascript',
    '.wasm': 'application/wasm',
    '.css': 'text/css',
    '.json': 'application/json',
    '.ttf': 'font/ttf',
    '.png': 'image/png',
    '.svg': 'image/svg+xml',
    '.webmanifest': 'application/manifest+json',
}

// Fichiers demandés à l'installation de la version hors ligne : leur heure dans le journal aide à comprendre un blocage.
const OFFLINE_FILES = ['/sw.js', '/offline-files.json', '/offline-icons.json']

// [head] : code ajouté au début de la page, pour les besoins d'un essai.
export async function start(root, port, head = '') {
    const server = createServer(async (request, response) => {
        const path = decodeURIComponent(new URL(request.url, 'http://localhost').pathname)
        if (OFFLINE_FILES.includes(path)) console.log(`  ${new Date().toISOString().slice(11, 19)} demande de ${path}`)
        const file = join(root, normalize(path === '/' ? '/index.html' : path))
        try {
            let body = await readFile(file)
            if (head && file.endsWith('index.html')) body = String(body).replace('<head>', `<head>${head}`)
            response.writeHead(200, {
                'Content-Type': TYPES[extname(file)] ?? 'application/octet-stream',
                'Cross-Origin-Opener-Policy': 'same-origin',
                'Cross-Origin-Embedder-Policy': 'require-corp',
                'Cache-Control': 'no-cache',
            })
            response.end(body)
        } catch {
            response.writeHead(404).end()
        }
    })
    await new Promise((resolve) => server.listen(port, resolve))
    return {
        async stop() {
            server.closeAllConnections()
            await new Promise((resolve) => server.close(resolve))
        },
    }
}
