---
title: Find a rule
outline: false
aside: false
---

<script setup>
import { computed, ref } from 'vue'
import { data as rules } from './catalog.data.mjs'

const query = ref('')
const set = ref('')
const severity = ref('')
const fix = ref('')

const results = computed(() => {
  const words = query.value.trim().toLowerCase().split(/\s+/)
  return rules.filter(rule => {
    const text = (rule.id + ' ' + rule.purpose).toLowerCase()
    return (!set.value || rule.set === set.value)
      && (!severity.value || rule.severity === severity.value)
      && (!fix.value || rule.fix === fix.value)
      && words.every(word => text.includes(word))
  })
})

function clearFilters() {
  query.value = set.value = severity.value = fix.value = ''
}
</script>

# Find a rule

Search by ID or SQL keyword. Select a rule to see the SQL that triggers it and how to change the query.
The [standard rules](./standard.md) apply across dialects. Dialect rules run automatically for matching databases.
Suppression warnings are listed separately under [core diagnostics](../suppressions.md#core-diagnostics).

<div class="filters">
  <label>Rule or keyword
    <input type="search" v-model="query" placeholder="e.g. select, DROP COLUMN">
  </label>
  <label>Rule set
    <select v-model="set">
      <option value="">All sets</option>
      <option value="standard">Standard</option>
      <option value="postgres">PostgreSQL</option>
      <option value="mysql">MySQL</option>
      <option value="sqlite">SQLite</option>
      <option value="hsql">HSQL</option>
    </select>
  </label>
  <label>Severity
    <select v-model="severity">
      <option value="">All levels</option>
      <option>Error</option>
      <option>Warning</option>
      <option>Info</option>
    </select>
  </label>
  <label>Fix
    <select v-model="fix">
      <option value="">Any</option>
      <option>Safe</option>
      <option>Unsafe</option>
      <option>None</option>
    </select>
  </label>
</div>

<div class="result-count">
  <span role="status">{{ results.length }} of {{ rules.length }} rules</span>
  <button type="button" @click="clearFilters">Clear filters</button>
</div>

<div v-for="rule in results" :key="rule.id" class="rule">
  <div>
    <a :href="'/rules/' + rule.set + '.html#' + rule.anchor"><code>{{ rule.id }}</code></a>
    <div>{{ rule.purpose }}</div>
  </div>
  <div class="policy">
    <span>{{ rule.severity }}</span>
    <span v-if="rule.enabled === 'Off'">Off by default</span>
    <span v-if="rule.fix !== 'None'">{{ rule.fix }} fix</span>
  </div>
</div>

<style scoped>
.filters, .rule, .result-count {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 14px;
  line-height: 1.6;
}
.filters {
  flex-wrap: wrap;
  margin-top: 24px;
}
.filters label {
  flex: 1 1 100px;
  font-weight: 600;
}
.filters label:first-child {
  flex: 2 1 185px;
}
.filters input, .filters select {
  width: 100%;
  height: 40px;
  margin-top: 4px;
  border: 1px solid var(--vp-c-border);
  border-radius: 6px;
  padding: 0 10px;
  font-weight: 400;
  background: var(--vp-c-bg);
  appearance: auto;
}
.filters select { cursor: pointer; }
.filters :is(input, select):focus-visible, .result-count button:focus-visible {
  outline: 2px solid var(--vp-c-brand-1);
  outline-offset: 1px;
}
.result-count {
  margin: 16px 0 6px;
  color: var(--vp-c-text-2);
}
.result-count button { color: var(--vp-c-brand-1); }
.rule {
  border-top: 1px solid var(--vp-c-divider);
  padding: 14px 0;
  align-items: baseline;
}
.rule a {
  display: inline-block;
  overflow-wrap: anywhere;
  margin-bottom: 4px;
}
.policy {
  min-width: 110px;
  text-align: right;
  color: var(--vp-c-text-2);
  font-size: 13px;
}
.policy span { display: block; }
@media (max-width: 639px) {
  .filters label:first-child { flex-basis: 100%; }
  .rule { display: block; }
  .policy {
    margin-top: 4px;
    display: flex;
    gap: 16px;
  }
}
</style>
