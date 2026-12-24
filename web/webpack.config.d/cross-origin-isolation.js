// La base SQLite du navigateur (VFS « opfs » de SQLite WASM) utilise SharedArrayBuffer, disponible seulement
// si la page est isolée (cross-origin isolation). Le serveur de développement envoie donc ces en-têtes ;
// en production, ils sont dans le fichier _headers (Cloudflare Pages).
;(function (config) {
    if (config.devServer) {
        config.devServer.headers = [
            { key: 'Cross-Origin-Opener-Policy', value: 'same-origin' },
            { key: 'Cross-Origin-Embedder-Policy', value: 'require-corp' },
        ]
    }
})(config)
