<template>
  <v-container fluid>
    <v-card elevation="2" class="mb-6" color="secondary" dark>
      <v-card-title>
        <div>
          <!-- <h1 class="headline">Gruppen</h1>
          <p>Gruppenverwaltung für Telegram Kommunikation</p> -->
        </div>
        <v-spacer />
        <v-btn color="primary" @click="openDialog">+ Gruppe hinzufügen</v-btn>
      </v-card-title>

      <v-data-table
        :headers="headers"
        :items="gruppen"
        item-key="id"
        class="elevation-1"
        disable-sort
      >
        <template #item.personIds="{ item }">
          <v-chip-group column>
            <v-chip v-for="personId in item.personIds" :key="personId" small>
              {{ personId }}
            </v-chip>
          </v-chip-group>
        </template>

        <template #item.actions="{ item }">
          <v-btn icon color="primary" @click="editGroup(item)" title="Bearbeiten">
            <v-icon>mdi-pencil</v-icon>
          </v-btn>
          <v-btn icon color="error" @click="openDeleteDialog(item)" title="Löschen">
            <v-icon>mdi-delete</v-icon>
          </v-btn>
        </template>
      </v-data-table>
    </v-card>

    <!-- Add/Edit Dialog -->
    <v-dialog v-model="showDialog" max-width="600" persistent>
      <v-card>
        <v-card-title>
          {{ editingGroup ? 'Gruppe bearbeiten' : 'Neue Gruppe hinzufügen' }}
        </v-card-title>
        <v-card-text>
          <v-form @submit.prevent="saveGroup">
            <v-text-field
              label="Name"
              v-model="formData.name"
              required
              :error-messages="formErrors.name"
            />
            <v-select
              label="Personen"
              :items="personen"
              item-value="id"
              item-title="name"
              v-model="formData.selectedPersonIds"
              multiple
              chips
              :menu-props="{ maxHeight: '300px' }"
              :error-messages="formErrors.personIds"
            />
          </v-form>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn text @click="closeDialog">Abbrechen</v-btn>
          <v-btn color="black" :disabled="!formData.name.trim()"
            @click="saveGroup">
            {{ editingGroup ? 'Speichern' : 'Hinzufügen' }}
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Delete Dialog -->
    <v-dialog v-model="showDeleteDialog" max-width="420" persistent>
      <v-card>
        <v-card-title>Gruppe löschen?</v-card-title>
        <v-card-text>
          <p>Sind Sie sicher, dass Sie die Gruppe <strong>{{ groupToDelete?.name }}</strong> löschen möchten?</p>
          <p class="warning-text">Diese Aktion kann nicht rückgängig gemacht werden.</p>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn text @click="closeDeleteDialog">Abbrechen</v-btn>
          <v-btn color="error" @click="confirmDelete">Ja, löschen</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </v-container>
</template>

<script setup lang="ts">
import { ref, onMounted,onBeforeUnmount} from 'vue'

function handleEnter(e: KeyboardEvent) {
  if (e.key === 'Enter') {
    saveGroup()
  }
}

onMounted(() => window.addEventListener('keydown', handleEnter))
onBeforeUnmount(() => window.removeEventListener('keydown', handleEnter))

interface Person {
  id: number
  name: string
  aktiv?: boolean
  telegramChatId?: number
  groupIds?: number[]
}

interface Group {
  id: number
  name: string
  personIds: number[]
}

interface FormData {
  name: string
  selectedPersonIds: number[]
}

interface FormErrors {
  name: string[]
  personIds: string[]
}

const API_URL = '/api/group'
const PERSON_API_URL = '/api/person'

const gruppen = ref<Group[]>([])
const personen = ref<Person[]>([])
const showDialog = ref(false)
const showDeleteDialog = ref(false)
const editingGroup = ref<Group | null>(null)
const groupToDelete = ref<Group | null>(null)
const formData = ref<FormData>({
  name: '',
  selectedPersonIds: []
})
const formErrors = ref<FormErrors>({
  name: [],
  personIds: []
})

const headers = ref([
  { title: 'ID', key: 'id' },
  { title: 'Name', key: 'name' },
  { title: 'Personen', key: 'personIds' },
  { title: 'Aktionen', key: 'actions' }
])

const loadGruppen = async () => {
  try {
    const response = await fetch(API_URL)
    if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
    gruppen.value = await response.json()
  } catch (error) {
    console.error('Fehler beim Laden der Gruppen:', error)
    alert('Fehler beim Laden der Gruppen')
  }
}

const loadPersonen = async () => {
  try {
    const response = await fetch(PERSON_API_URL)
    if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
    personen.value = await response.json()
  } catch (error) {
    console.error('Fehler beim Laden der Personen:', error)
    alert('Fehler beim Laden der Personen')
  }
}

onMounted(() => {
  loadGruppen()
  loadPersonen()
})

const openDialog = () => {
  editingGroup.value = null
  resetForm()
  showDialog.value = true
}

const editGroup = (group: Group) => {
  editingGroup.value = group
  formData.value = {
    name: group.name,
    selectedPersonIds: [...group.personIds]
  }
  showDialog.value = true
}

const closeDialog = () => {
  showDialog.value = false
  editingGroup.value = null
  resetForm()
}

const openDeleteDialog = (group: Group) => {
  groupToDelete.value = group
  showDeleteDialog.value = true
}

const closeDeleteDialog = () => {
  showDeleteDialog.value = false
  groupToDelete.value = null
}

const confirmDelete = async () => {
  if (!groupToDelete.value) return
  try {
    const response = await fetch(`${API_URL}/${groupToDelete.value.id}`, { method: 'DELETE' })
    if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
    gruppen.value = gruppen.value.filter(g => g.id !== groupToDelete.value!.id)
    closeDeleteDialog()
  } catch (error) {
    console.error('Fehler beim Löschen der Gruppe:', error)
    alert('Fehler beim Löschen der Gruppe')
  }
}

const resetForm = () => {
  formData.value = {
    name: '',
    selectedPersonIds: []
  }
  formErrors.value = {
    name: [],
    personIds: []
  }
}

const saveGroup = async () => {
  if (!formData.value.name.trim()) return

  const personIds = [...formData.value.selectedPersonIds]

  try {
    let response: Response
    if (editingGroup.value) {
      response = await fetch(`${API_URL}/${editingGroup.value.id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name: formData.value.name.trim(), personIds })
      })
    } else {
      response = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name: formData.value.name.trim(), personIds })
      })
    }

    if (!response.ok) {
      // Backend-Fehler verarbeiten
      const errorData = await response.json()
      if (errorData.message) {
        if (errorData.message.includes('Gruppenname')) {
          formErrors.value.name = [errorData.message]
        } else if (errorData.message.includes('Person')) {
          formErrors.value.personIds = [errorData.message]
        } else {
          alert(errorData.message)
        }
      } else {
        throw new Error(`HTTP error! status: ${response.status}`)
      }
      return
    }

    if (editingGroup.value) {
      const updatedGroup = await response.json()
      const index = gruppen.value.findIndex(g => g.id === editingGroup.value!.id)
      if (index !== -1) gruppen.value[index] = updatedGroup
    } else {
      const newGroup = await response.json()
      gruppen.value.push(newGroup)
    }
    closeDialog()
  } catch (error) {
    console.error('Fehler beim Speichern der Gruppe:', error)
    alert('Fehler beim Speichern der Gruppe')
  }
}
</script>

<style scoped>
.headline {
  margin: 0;
}
.warning-text {
  color: #dc3545;
  font-weight: 500;
}
</style>
