import { defineConfig } from 'vitepress'

export default defineConfig({
  title: 'sqldelight-check',
  description: 'Lint and format SQLDelight queries and migrations with Gradle. Find rule examples, configure fixes and review CI reports.',
  lang: 'en-US',
  sitemap: { hostname: 'https://sqldelight-check.s7a.dev' },
  themeConfig: {
    search: { provider: 'local' },
    socialLinks: [{ icon: 'github', link: 'https://github.com/sya-ri/sqldelight-check' }],
    nav: [
      { text: 'Guide', link: '/getting-started' },
      { text: 'Rules', link: '/rules/' },
      { text: 'API', link: '/api/', target: '_self' },
      { text: 'Changelog', link: '/changelog' },
    ],
    sidebar: [
      {
        text: 'Gradle plugin',
        items: [
          { text: 'Getting started', link: '/getting-started' },
          { text: 'Configure rules and fixes', link: '/configuration' },
          { text: 'Suppressions and baselines', link: '/suppressions' },
          { text: 'Reports and CI', link: '/reports' },
        ],
      },
      {
        text: 'Rule reference',
        items: [
          { text: 'Find a rule', link: '/rules/' },
          { text: 'Standard', link: '/rules/standard' },
          { text: 'PostgreSQL', link: '/rules/postgres' },
          { text: 'MySQL', link: '/rules/mysql' },
          { text: 'SQLite', link: '/rules/sqlite' },
          { text: 'HSQL', link: '/rules/hsql' },
        ],
      },
      {
        text: 'Extensions',
        items: [
          { text: 'Write a rule set', link: '/rule-set-authors' },
          { text: 'Build a reporter', link: '/reporter-authors' },
          { text: 'Add a dialect', link: '/dialects-authors' },
          { text: 'API reference', link: '/api/', target: '_self' },
          { text: 'Changelog', link: '/changelog' },
        ],
      },
    ],
    footer: {
      message: 'Released under the <a href="https://github.com/sya-ri/sqldelight-check/blob/main/LICENSE">MIT License</a>.',
    },
  },
})
