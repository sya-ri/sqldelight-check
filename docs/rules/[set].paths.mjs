import { readRuleSets } from '../.vitepress/rules.mjs'

export default {
  paths() {
    return readRuleSets().map(({ set, markdown, rules }) => {
      // The site has one searchable index. Place each row's defaults by its example.
      const remaining = new Map(rules.map(rule => [rule.id, rule]))
      const content = markdown
        .replace(/## Rule summary\n\n(?:\|.*\n)+/, '')
        .replace(/^(###? `([\w:-]+)`)$/gm, (_, heading, id) => {
          const rule = remaining.get(id)
          if (!rule) throw new Error(`Unexpected rule heading ${id}`)
          remaining.delete(id)
          const status = rule.enabled === 'Off' ? 'Off by default' : 'On by default'
          const fix = rule.fix === 'None' ? 'No automatic fix' : `${rule.fix} fix`
          return `${heading} {#${rule.anchor}}\n\n**${rule.severity}**. ${status}. ${fix}.`
        })
      if (remaining.size) throw new Error(`Missing examples for ${[...remaining.keys()]}`)
      return { params: { set }, content }
    })
  },
}
