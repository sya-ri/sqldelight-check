import { globSync, readFileSync } from 'node:fs'
import { dirname } from 'node:path'

function read(file) {
  return readFileSync(file, 'utf8')
}

// Only export rules registered by a built-in provider. Each module README supplies
// the wording, fix policy and examples shared by GitHub and the site.
export function readRuleSets() {
  return globSync('rules/*/src/main/kotlin/**/*RuleSetProvider.kt').sort().map(file => {
    const provider = read(file)
    const set = provider.match(/RuleSetId\("([\w-]+)"\)/)[1]
    const markdown = read(`rules/${set}/README.md`)
    const rows = new Map()
    for (const line of markdown.split('\n').filter(line => line.startsWith('| [`'))) {
      const [, link, enabled, severity, fix, purpose] = line.split('|').map(cell => cell.trim())
      const [, id, anchor] = link.match(/^\[`([\w:-]+)`\]\(#([\w-]+)\)$/)
      if (rows.has(id) || anchor !== id.replace(':', '') || !purpose) {
        throw new Error(`Invalid rule summary for ${id}`)
      }
      rows.set(id, { set, id, anchor, enabled, severity, fix, purpose: purpose.replaceAll('`', '') })
    }

    const sourceDir = dirname(file)
    const rules = Array.from(provider.matchAll(/RuleProvider\(::(\w+)\)/g), ([, name]) => {
      const source = read(`${sourceDir}/rules/${name}.kt`)
      const id = set + ':' + source.match(/RuleId\("([\w-]+)"\)/)[1]
      const rule = rows.get(id)
      const severity = source.match(/defaultSeverity.*?Severity\.(\w+)/)[1]
      const disabled = /defaultEnable.*=\s*false|override val deprecation\b/.test(source)
      const safety = source.match(/FixSafety\.(Safe|Unsafe)/)?.[1]
      if (!rule || rule.severity !== severity || rule.enabled !== (disabled ? 'Off' : 'On') ||
          !['Safe', 'Unsafe', 'None'].includes(rule.fix) || (safety && rule.fix !== safety)) {
        throw new Error(`Update the summary for ${id} in rules/${set}/README.md`)
      }
      rows.delete(id)
      return rule
    })
    if (rows.size || !rules.length) throw new Error(`Check the registered rules for ${set}: ${[...rows.keys()]}`)
    return { set, markdown, rules }
  })
}
