<template>
  <v-container fluid>
    <v-card elevation="2" class="mb-6" color="secondary" dark>
      <v-card-title>
        <div>
          <!-- <h1 class="headline">Personen</h1>
          <p>Personenverwaltung für Telegram Kommunikation</p> -->
        </div>
        <v-spacer />
        <v-btn color="primary" @click="openDialog">+ Person hinzufügen</v-btn>
      </v-card-title>

      <v-data-table
        :headers="headers"
        :items="personen"
        item-key="id"
        class="elevation-1"
        disable-sort
      >
        <template #item.aktiv="{ item }">
          <v-chip :color="item.aktiv ? 'success' : 'error'" text-color="white" small>
            {{ item.aktiv ? 'Ja' : 'Nein' }}
          </v-chip>
        </template>

        <template #item.groupIds="{ item }">
          <v-chip-group column>
            <v-chip v-for="groupId in item.groupIds" :key="groupId" small>
              {{ getGroupName(groupId) }}
            </v-chip>
          </v-chip-group>
        </template>

        <template #item.actions="{ item }">
          <v-btn icon color="primary" @click="editPerson(item)" title="Bearbeiten">
            <v-icon>mdi-pencil</v-icon>
          </v-btn>
          <v-btn icon color="error" @click="openDeleteDialog(item)" title="Löschen">
            <v-icon>mdi-delete</v-icon>
          </v-btn>
        </template>
      </v-data-table>
    </v-card>

    <!-- Add/Edit Dialog -->
    <v-dialog v-model="showDialog" max-width="560" persistent>
      <v-card>
        <v-card-title>
          {{ editingPerson ? 'Person bearbeiten' : 'Neue Person hinzufügen' }}
        </v-card-title>
        <v-card-text>
          <v-form @submit.prevent="savePerson">
            <v-text-field
              label="Name"
              v-model="formData.name"
              required
            />
            <v-text-field
              label="Telegram Chat ID (für Nachrichten benötigt)"
              v-model.number="formData.telegramChatId"
              type="number"
              hint="Die numerische Chat ID aus Telegram (z.B. 123456789)"
              persistent-hint
            />
            <v-switch
              v-model="formData.aktiv"
              label="Aktiv"
            />
            <v-select
              label="Gruppen"
              v-model="formData.selectedGroupIds"
              :items="gruppen"
              item-title="name"
              item-value="id"
              multiple
              chips
              clearable
            />
          </v-form>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn text @click="closeDialog">Abbrechen</v-btn>
          <v-btn color="black" :disabled="!formData.name.trim()" @click="savePerson">
            {{ editingPerson ? 'Speichern' : 'Hinzufügen' }}
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Delete Dialog -->
    <v-dialog v-model="showDeleteDialog" max-width="420" persistent>
      <v-card>
        <v-card-title>Person löschen?</v-card-title>
        <v-card-text>
          <p>Sind Sie sicher, dass Sie die Person <strong>{{ personToDelete?.name }}</strong> löschen möchten?</p>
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
    savePerson()
  }
}

onMounted(() => window.addEventListener('keydown', handleEnter))
onBeforeUnmount(() => window.removeEventListener('keydown', handleEnter))


interface Person {
  id: number
  name: string
  aktiv: boolean
  telegramChatId?: number
  groupIds: number[]
}

interface Group {
  id: number
  name: string
  personIds: number[]
}

interface FormData {
  name: string
  aktiv: boolean
  telegramChatId?: number
  selectedGroupIds: number[]
}

const PERSON_API_URL = '/api/person'
const GROUP_API_URL = '/api/group'

const personen = ref<Person[]>([])
const gruppen = ref<Group[]>([])
const showDialog = ref(false)
const showDeleteDialog = ref(false)
const editingPerson = ref<Person | null>(null)
const personToDelete = ref<Person | null>(null)
const formData = ref<FormData>({
  name: '',
  aktiv: true,
  telegramChatId: undefined,
  selectedGroupIds: []
})

const headers = ref([
  { title: 'ID', key: 'id'},
  { title: 'Name', key: 'name' },
  { title: 'Aktiv', key: 'aktiv' },
  { title: 'Gruppen', key: 'groupIds' },
  { title: 'Aktionen', key: 'actions' }
])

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

const loadGruppen = async () => {
  try {
    const response = await fetch(GROUP_API_URL)
    if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
    gruppen.value = await response.json()
  } catch (error) {
    console.error('Fehler beim Laden der Gruppen:', error)
    alert('Fehler beim Laden der Gruppen')
  }
}

onMounted(() => {
  loadPersonen()
  loadGruppen()
})

const resetForm = () => {
  formData.value = {
    name: '',
    aktiv: true,
    selectedGroupIds: []
  }
}

const getGroupName = (groupId: number): string => {
  const group = gruppen.value.find(g => g.id === groupId)
  return group ? group.name : `ID: ${groupId}`
}

const openDialog = () => {
  editingPerson.value = null
  resetForm()
  showDialog.value = true
}

const editPerson = (person: Person) => {
  editingPerson.value = person
  formData.value = {
    name: person.name,
    aktiv: person.aktiv,
    telegramChatId: person.telegramChatId,
    selectedGroupIds: [...person.groupIds]
  }
  showDialog.value = true
}

const closeDialog = () => {
  showDialog.value = false
  editingPerson.value = null
  resetForm()
}


const openDeleteDialog = (person: Person) => {
  personToDelete.value = person
  showDeleteDialog.value = true
}

const closeDeleteDialog = () => {
  showDeleteDialog.value = false
  personToDelete.value = null
}

const confirmDelete = async () => {
  if (!personToDelete.value) return
  try {
    const response = await fetch(`${PERSON_API_URL}/${personToDelete.value.id}`, { method: 'DELETE' })
    if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
    personen.value = personen.value.filter(p => p.id !== personToDelete.value!.id)
    closeDeleteDialog()
  } catch (error) {
    console.error('Fehler beim Löschen der Person:', error)
    alert('Fehler beim Löschen der Person')
  }
}

// const getGroupName = (groupId: number): string => {
//   const group = gruppen.value.find(g => g.id === groupId)
//   return group ? group.name : `ID: ${groupId}`
// }

const savePerson = async () => {
  if (!formData.value.name.trim()) return

  try {
    if (editingPerson.value) {
      const response = await fetch(`${PERSON_API_URL}/${editingPerson.value.id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ 
          name: formData.value.name.trim(), 
          aktiv: formData.value.aktiv,
          telegramChatId: formData.value.telegramChatId || null,
          groupIds: formData.value.selectedGroupIds 
        })
      })
      if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
      const updatedPerson = await response.json()
      const index = personen.value.findIndex(p => p.id === editingPerson.value!.id)
      if (index !== -1) personen.value[index] = updatedPerson
    } else {
      const response = await fetch(PERSON_API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ 
          name: formData.value.name.trim(), 
          aktiv: formData.value.aktiv,
          telegramChatId: formData.value.telegramChatId || null,
          groupIds: formData.value.selectedGroupIds 
        })
      })
      if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
      const newPerson = await response.json()
      personen.value.push(newPerson)
    }
    closeDialog()
  } catch (error) {
    console.error('Fehler beim Speichern der Person:', error)
    alert('Fehler beim Speichern der Person')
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
