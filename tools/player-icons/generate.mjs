// Génère les icônes de joueurs et leur catalogue (voir README.md).
import { readdirSync, readFileSync, writeFileSync, mkdirSync, existsSync } from 'node:fs'
import { join } from 'node:path'
import svg2vectordrawable from 'svg2vectordrawable'

const fluent = process.argv[2]
if (!fluent) throw new Error('Usage : node generate.mjs <clone de fluentui-emoji>')
const root = new URL('../../', import.meta.url).pathname
const drawables = join(root, 'shared/src/commonMain/composeResources/drawable')
const catalogFile = join(root, 'shared/src/commonMain/kotlin/com/leclaude/skyjobar/ui/icons/PlayerIconCatalog.kt')

const emojibase = (lang) => JSON.parse(readFileSync(new URL(`node_modules/emojibase-data/${lang}/data.json`, import.meta.url)))
const key = (code) => code.toUpperCase().split(/[\s-]+/).filter((part) => part !== 'FE0F').join('-')
const index = (data) => new Map(data.map((entry) => [key(entry.hexcode), entry]))
const fr = index(emojibase('fr'))
const en = index(emojibase('en'))
const subgroups = JSON.parse(readFileSync(new URL('node_modules/emojibase-data/meta/groups.json', import.meta.url))).subgroups

const category = (group, subgroup) => {
    if (group === 'Objects') return 'OBJECTS'
    const name = subgroups[subgroup] ?? ''
    if (name.startsWith('animal')) return 'ANIMALS'
    if (name.startsWith('plant')) return 'PLANTS'
    throw new Error(`Sous-groupe inattendu : ${name}`)
}
const slug = (name) => name.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '')
const quote = (text) => JSON.stringify(text).replace(/\$/g, '\\$')

const assets = join(fluent, 'assets')
const icons = []
for (const folder of readdirSync(assets)) {
    const metadata = JSON.parse(readFileSync(join(assets, folder, 'metadata.json')))
    if (metadata.group !== 'Animals & Nature' && metadata.group !== 'Objects') continue
    const entryFr = fr.get(key(metadata.unicode))
    const entryEn = en.get(key(metadata.unicode))
    if (!entryFr || !entryEn) throw new Error(`Emoji inconnu d'emojibase : ${folder} (${metadata.unicode})`)
    const flat = join(assets, folder, 'Flat')
    const svg = readdirSync(flat).find((file) => file.endsWith('.svg'))
    icons.push({
        id: slug(folder),
        folder,
        svg: join(flat, svg),
        category: category(metadata.group, entryEn.subgroup),
        order: entryEn.order,
        nameFr: entryFr.label,
        nameEn: entryEn.label,
        keywords: [...new Set([entryFr.label, entryEn.label, ...(entryFr.tags ?? []), ...(entryEn.tags ?? [])])].join(' '),
    })
}
icons.sort((a, b) => a.order - b.order)
if (new Set(icons.map((icon) => icon.id)).size !== icons.length) throw new Error('Identifiants en double')

mkdirSync(drawables, { recursive: true })
for (const icon of icons) {
    const xml = await svg2vectordrawable(readFileSync(icon.svg, 'utf8'), { floatPrecision: 2, xmlTag: true })
    writeFileSync(join(drawables, `icon_${icon.id}.xml`), xml)
}

mkdirSync(join(catalogFile, '..'), { recursive: true })
const lines = icons.map((icon) =>
    `        PlayerIcon(${quote(icon.id)}, PlayerIconCategory.${icon.category}, ${quote(icon.nameFr)}, ${quote(icon.nameEn)}, ` +
    `${quote(icon.keywords)}, Res.drawable.icon_${icon.id}),`)
const imports = icons.map((icon) => `import com.leclaude.skyjobar.resources.icon_${icon.id}`).sort()
writeFileSync(catalogFile, `// Fichier généré par tools/player-icons/generate.mjs : ne pas modifier à la main.
// Icônes : Fluent Emoji (Microsoft, MIT), style Flat. Noms et mots-clés : emojibase-data (MIT).
@file:Suppress("MaxLineLength", "LargeClass", "ktlint")

package com.leclaude.skyjobar.ui.icons

import com.leclaude.skyjobar.resources.Res
${imports.join('\n')}

/** Toutes les icônes de joueurs (${icons.length}), dans l'ordre Unicode. */
internal val playerIconCatalog: List<PlayerIcon> by lazy {
    listOf(
${lines.join('\n')}
    )
}
`)
console.log(`${icons.length} icônes générées`)
