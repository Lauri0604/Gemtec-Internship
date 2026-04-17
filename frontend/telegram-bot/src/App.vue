<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const isMenuOpen = ref(true)
const isSubMenuOpen = ref(true)
const route = useRoute()
const router = useRouter()
const selectedPath = ref(route.path)

const botanSrc = new URL('/src/assets/BOTAN.svg', import.meta.url).href

const menuItems = [
  { title: 'Personen', path: '/personen', icon: 'mdi-account-multiple' },
  { title: 'Gruppen', path: '/gruppen', icon: 'mdi-account-group' },
  { title: 'Nachrichten', path: '/nachrichten', icon: 'mdi-message-text' }
]

const currentTab = computed(() => {
  const item = menuItems.find((menu) => menu.path === selectedPath.value)
  return item ? item.title : 'Kein Bereich'
})

const toggleMenu = () => {
  isMenuOpen.value = !isMenuOpen.value
}

const toggleSubMenu = () => {
  isSubMenuOpen.value = !isSubMenuOpen.value
}

const goTo = (path: string) => {
  router.push(path).then(() => {
    selectedPath.value = path
  })
}

watch(
  () => route.path,
  (newPath) => {
    selectedPath.value = newPath
  }
)
</script>

<template>
  <v-app>

    <v-navigation-drawer app v-model="isMenuOpen" width="260" color="secondary" dark permanent>
      <v-sheet class="d-flex align-center pa-4" elevation="0" color="secondary">
        <img :src="botanSrc" alt="BOTAN" height="90" class="me-3" />
      </v-sheet>

      <v-divider />
   
      <v-list nav density="compact">
        <v-list-item @click="toggleSubMenu">
    
        <!-- Linkes Icon -->
        <template #prepend>
          <v-icon>mdi-robot</v-icon>
        </template>

        <!-- Titel -->       
        <v-list-item-title link style="font-size: 0.9rem; font-weight: bold;">
          Kommunikation
        </v-list-item-title>


        <!-- Rechtes Icon (Chevron) -->
        <template #append>
          <v-icon size="20">
            {{ isSubMenuOpen ? 'mdi-chevron-up' : 'mdi-chevron-down' }}
          </v-icon>
        </template>

      </v-list-item>

        <v-expand-transition>
          <div v-show="isSubMenuOpen">
            <v-list-item
              v-for="item in menuItems"
              :key="item.path"
              @click="goTo(item.path)"
              link
              :class="{ 'bg-primary text-black': selectedPath === item.path }"
              class="ms-4"
            >
              <template #prepend>
                <v-icon>{{ item.icon }}</v-icon>
              </template>

              <v-list-item-title>
                {{ item.title }}
              </v-list-item-title>
            </v-list-item>
          </div>
        </v-expand-transition>
      </v-list>
    </v-navigation-drawer>

    <v-toolbar app color="primary" dark dense>
      <v-spacer />
      <v-toolbar-title>
        <span class="ms-4 subtitle-2">{{ currentTab }}</span>
      </v-toolbar-title> 
      <v-spacer />
    </v-toolbar>

    <v-divider></v-divider>

    <v-main>
      <v-container fluid class="pa-4">
        <router-view />
      </v-container>
    </v-main>
  </v-app>
</template>

<style scoped>
html, body, #app {
  height: 100%;
}
</style>
