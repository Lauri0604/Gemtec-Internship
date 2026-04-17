import './assets/main.css'

import { createApp } from 'vue'
// import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'

// import 'vuetify/styles'
import { createVuetify } from 'vuetify'
import { aliases, mdi } from 'vuetify/iconsets/mdi'
import '@mdi/font/css/materialdesignicons.css'
import { onMounted, onBeforeUnmount } from 'vue'



const vuetify = createVuetify({
  theme: {
    defaultTheme: 'light',
    themes: {
      light: {
        colors: {
          primary: '#FFFFFF',
          secondary: '#FFFFFF',
          success: '#03A9F4',
          error: '#FF5252',
          // black: '#000000',
        },
      },
    },
  },
  defaults: {
    VSwitch: {
      color: 'primary',
      ripple: false,
      density: 'compact', // ⚠️ "dense" ist Vuetify 2, in V3 heißt es so
    },
  },

  // 👉 ICON KONFIGURATION
  icons: {
    defaultSet: 'mdi',
    aliases,
    sets: {
      mdi,
    },
  },
})

export default vuetify;

createApp(App)
  .use(router)
  .use(vuetify)   // ← DAS IST DER WICHTIGE TEIL
  .mount('#app')