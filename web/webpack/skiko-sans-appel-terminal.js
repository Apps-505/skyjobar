// Contournement d'un défaut de Safari 27.2, corrigé dans Safari 27.3 (WebKit 329421, Compose CMP-10986) : un appel de
// JavaScript vers WebAssembly placé en dernière position (« return f() ») peut recevoir NaN au lieu de 0 ou 1. Skiko, le
// moteur de dessin de Compose, passe par là pour chaque mesure de texte. Dans un try, l'appel n'est plus en dernière position.
// À retirer quand Safari 27.2 ne sera plus utilisé.
const WRAPPER = /export let (\w+) = \(\.\.\.a\) => \(\1 = loadedWasm\._\["\1"\]\)\(\.\.\.a\)/g

module.exports = function (source) {
    let count = 0
    const result = source.replace(WRAPPER, (_, name) => {
        count++
        return `export let ${name} = (...a) => { try { return (${name} = loadedWasm._["${name}"])(...a) } catch (error) { throw error } }`
    })
    // Skiko a changé de forme : ne pas publier un site sans la protection.
    if (count < 900) throw new Error(`Contournement de Safari 27.2 : ${count} fonctions de Skiko trouvées, plus de 900 attendues`)
    return result
}
