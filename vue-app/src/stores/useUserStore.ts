import type { Me, Permission } from '@shared/types'
import { defineStore } from 'pinia'
import { useApi } from '@/composables/useApi'

/**
 * Identity is client-side only - `AddDestinationRequest.addedBy` is a free-text field
 * with no auth behind it, so this is just a remembered display name.
 */
export const useUserStore = defineStore('userStore', {
  state: () => ({
    displayName: '' as string,
    locale: 'en' as string,
    theme: 'light' as 'light' | 'dark',
    /**
     * Bring-your-own-key for the AI assistant - the backend has no server-side
     * default, so this is required before the assistant works at all. Stored the
     * same way as the rest of this store (persisted plaintext in localStorage);
     * it is sent with every assistant chat request and never touches any other
     * endpoint. Only ever set via `setAiApiKey` after the Settings page has
     * confirmed it against `POST /api/assistant/validate-key` - there is no
     * unvalidated-but-present state.
     */
    aiApiKey: '' as string,
    /** ISO timestamp of the last successful validation; null iff `aiApiKey` is empty. */
    aiApiKeyValidatedAt: null as string | null,
    /** The card holder, from `GET /api/me`. Never persisted - the server is the source of truth. */
    me: null as Me | null,
    meLoaded: false,
  }),

  getters: {
    /** What to send as `addedBy`; the backend caps it at 100 chars. */
    attribution: (state): string | undefined =>
      state.displayName.trim()
        ? state.displayName.trim().slice(0, 100)
        : undefined,

    hasName: state => state.displayName.trim().length > 0,

    hasAiApiKey: state => state.aiApiKey.trim().length > 0,

    can: state => (permission: Permission): boolean =>
      state.me?.permissions.includes(permission) ?? false,
  },

  actions: {
    async loadMe () {
      try {
        this.me = await useApi().getMe()
      } catch {
        this.me = null
      }
      this.meLoaded = true
    },
    setDisplayName (name: string) {
      this.displayName = name
    },
    setLocale (locale: string) {
      this.locale = locale
    },
    toggleTheme () {
      this.theme = this.theme === 'light' ? 'dark' : 'light'
    },
    setAiApiKey (key: string, validatedAt: string) {
      this.aiApiKey = key
      this.aiApiKeyValidatedAt = validatedAt
    },
    clearAiApiKey () {
      this.aiApiKey = ''
      this.aiApiKeyValidatedAt = null
    },
  },

  persist: {
    pick: ['displayName', 'locale', 'theme', 'aiApiKey', 'aiApiKeyValidatedAt'],
  },
})
