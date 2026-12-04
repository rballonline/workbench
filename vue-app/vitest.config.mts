import { configDefaults, defineConfig, mergeConfig } from 'vitest/config'
import viteConfig from './vite.config.mts'

// Tests don't need Vuetify's themed Sass; its virtual style modules also don't resolve
// reliably under Vitest, so the style plugin is left out and css is stubbed instead.
const plugins = (viteConfig.plugins ?? [])
  .flat(Infinity as 1)
  .filter(p => !(p && typeof p === 'object' && 'name' in p && p.name === 'vuetify:styles'))

export default mergeConfig(
  { ...viteConfig, plugins },
  defineConfig({
    test: {
      environment: 'jsdom',
      globals: false,
      css: false,
      exclude: [...configDefaults.exclude, 'e2e/**'],
      server: { deps: { inline: ['vuetify'] } },
      coverage: {
        provider: 'v8',
        reporter: ['text-summary', 'json-summary', 'html'],
        include: ['src/**/*.{ts,vue}'],
        exclude: ['src/**/__tests__/**', 'src/**/*.d.ts', 'src/main.ts', 'src/locales/**'],
      },
    },
  }),
)
