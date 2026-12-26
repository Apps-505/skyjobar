// Protège les appels à Skiko du défaut de Safari 27.2 : voir web/webpack/skiko-sans-appel-terminal.js.
;(function (config) {
    config.module.rules.push({
        test: /skiko\.mjs$/,
        // La configuration est assemblée dans build/wasm/packages/skyjobar.
        use: [require('path').resolve(__dirname, '../../../../web/webpack/skiko-sans-appel-terminal.js')],
    })
})(config)
