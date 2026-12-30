import { readRuleSets } from '../.vitepress/rules.mjs'

export default {
  watch: ['../../rules/*/README.md', '../../rules/*/src/main/kotlin/**/*Rule*.kt'],
  load() {
    return readRuleSets().flatMap(({ rules }) => rules).sort((a, b) => a.id.localeCompare(b.id))
  },
}
