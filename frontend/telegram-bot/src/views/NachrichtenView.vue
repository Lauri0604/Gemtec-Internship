<template>
  <div class="nachrichten-view">
    <v-container>
      <v-row>
        <v-col cols="12">
          <h1>Nachrichtenverwaltung</h1>
        </v-col>
      </v-row>

      <v-row>
        <v-col cols="12">
          <v-card>
            <v-tabs v-model="activeTab" bg-color="primary">
              <v-tab value="send">
                <v-icon start>mdi-send</v-icon>
                Nachricht senden
              </v-tab>
              <v-tab value="history">
                <v-icon start>mdi-history</v-icon>
                Status / Verlauf
              </v-tab>
            </v-tabs>

            <v-card-text>
              <v-window v-model="activeTab">
                <!-- Tab: Nachricht senden -->
                <v-window-item value="send">
                  <v-row class="mt-4">
                    <!-- Linke Seite: Gruppe wählen, Nachrichtstitel und Nachrichtentext -->
                    <v-col cols="12" md="6">
                      <v-select
                        v-model="selectedGroup"
                        :items="groups"
                        item-title="name"
                        item-value="id"
                        label="Gruppe wählen"
                        outlined
                        dense
                        @update:model-value="onGroupSelected"
                      ></v-select>

                      <!-- Nachrichtstitel -->
                      <!-- <v-card variant="outlined" class="pa-4 elevation-0">
                        <v-card-text> -->
                          <v-text-field
                            v-model="messageTitle"
                            label="Nachrichtstitel"
                            outlined
                            dense
                            counter="100"
                            maxlength="100"
                          ></v-text-field>
                        <!-- </v-card-text>
                      </v-card> -->

                      <!-- Nachrichtentext -->
                      
                    </v-col>

                    <!-- Rechte Seite: Empfänger Vorschau -->
                    <v-col cols="12" md="6">
                      <v-card v-if="selectedGroup" variant="outlined" class="bg-grey-lighten-5">
                        <v-card-title class="text-subtitle-2">
                          Empfänger Vorschau
                        </v-card-title>
                        <v-card-text>
                          <v-chip-group>
                            <v-chip
                              v-for="recipient in currentGroupRecipients"
                              :key="recipient.id"
                              color="primary"
                              variant="outlined"
                            >
                              {{ recipient.name }}
                            </v-chip>
                          </v-chip-group>
                          <p v-if="currentGroupRecipients.length === 0" class="text-grey">
                            Keine aktiven Empfänger in dieser Gruppe
                          </p>
                        </v-card-text>
                      </v-card>
                      <v-card v-else variant="outlined" class="bg-grey-lighten-5">
                        <v-card-text class="text-grey">
                          Wählen Sie eine Gruppe, um Empfänger anzuzeigen
                        </v-card-text>
                      </v-card>
                    </v-col>
                  </v-row>

                  <v-row class="mt-4">
                    <v-textarea
                      v-model="messageContent"
                      label="Nachricht schreiben"
                      outlined
                      dense
                      rows="8"
                      counter="1000"
                      maxlength="1000"
                    ></v-textarea>
                  </v-row>

                  <!-- Buttons -->
                  <v-row class="mt-4">
                    <v-col cols="12" sm="6">
                      <v-btn
                        color="success"
                        size="large"
                        block
                        @click="sendMessage"
                      >
                        <v-icon start>mdi-send</v-icon>
                        Nachricht senden
                      </v-btn>
                    </v-col>
                    <v-col cols="12" sm="6">
                      <v-btn
                        color="error"
                        variant="outlined"
                        size="large"
                        block
                        @click="deleteMessage"
                      >
                        <v-icon start>mdi-delete</v-icon>
                        Nachricht löschen
                      </v-btn>
                    </v-col>
                  </v-row>
                </v-window-item>

                <!-- Tab: Status / Verlauf -->
                <v-window-item value="history">
                  <v-row class="mt-4">
                    <v-col cols="12">
                      <v-data-table
                        v-model:sort-by="sortBy"
                        :headers="tableHeaders"
                        :items="filteredHistoryItems"
                        :items-per-page="10"
                        sort-asc
                      >
                        <template #item.sentAt="{ item }">
                          {{ formatDate(item.sentAt) }}
                        </template>

                        <template #item.status="{ item }">
                          {{ item.status || '(keine Bestätigung)' }}
                        </template>

                        <template #item.actions="{ item }">
                          <v-btn icon color="primary" @click="editMessage(item)" title="Bearbeiten">
                            <v-icon>mdi-pencil</v-icon>
                          </v-btn>
                          <v-btn icon color="error" @click="deleteHistoryMessage(item)" title="Nachricht löschen">
                            <v-icon>mdi-delete</v-icon>
                          </v-btn>
                        </template>

                        <template #header.status="{ column }">
                          <div class="d-flex align-center gap-2">
                            <span>{{ column.title }}</span>
                            <v-menu>
                              <template #activator="{ props }">
                                <v-btn
                                  v-bind="props"
                                  size="x-small"
                                  icon="mdi-filter"
                                  variant="text"
                                ></v-btn>
                              </template>
                              <v-list>
                                <v-list-item
                                  @click="toggleStatusFilter('')"
                                  :active="statusFilter === ''"
                                >
                                  <template #prepend>
                                    <v-checkbox
                                      :model-value="statusFilter === ''"
                                      readonly
                                    ></v-checkbox>
                                  </template>
                                  <v-list-item-title>Alle</v-list-item-title>
                                </v-list-item>
                                <v-divider></v-divider>
                                <v-list-item
                                  v-for="name in uniqueStatusNames"
                                  :key="name"
                                  @click="toggleStatusFilter(name)"
                                  :active="statusFilter === name"
                                >
                                  <template #prepend>
                                    <v-checkbox
                                      :model-value="statusFilter === name"
                                      readonly
                                    ></v-checkbox>
                                  </template>
                                  <v-list-item-title>{{ name }}</v-list-item-title>
                                </v-list-item>
                              </v-list>
                            </v-menu>
                          </div>
                        </template>
                      </v-data-table>
                    </v-col>
                  </v-row>
                </v-window-item>
              </v-window>
            </v-card-text>
          </v-card>
        </v-col>
      </v-row>
    </v-container>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'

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

interface HistoryItem {
  id: string
  group: string
  groupId?: number
  title: string
  content?: string
  status: string
  sentAt?: string
  errorMessage?: string
  assigneeName?: string
}

const PERSON_API_URL = '/api/person'
const GROUP_API_URL = '/api/group'
const HISTORY_API_URL = '/api/message'

// State
const activeTab = ref('send')
const selectedGroup = ref<number | null>(null)
const messageTitle = ref('')
const messageContent = ref('')
const sortBy = ref<{ key: string; order: 'asc' | 'desc' }[]>([{ key: 'sentAt', order: 'desc' }])
const statusFilter = ref('')

const groups = ref<Group[]>([])
const personen = ref<Person[]>([])

// Beispieldaten für Verlauf
const historyItems = ref<HistoryItem[]>([
])

// Polling
let pollInterval: ReturnType<typeof setInterval> | null = null

// Table headers
const tableHeaders = ref<Array<{ title: string; key: string; sortable: boolean; align?: 'start' | 'end' | 'center' }>>([
  { title: 'Gruppe', key: 'group', sortable: true },
  { title: 'Datum', key: 'sentAt', sortable: true, align: 'start' },
  { title: 'Nachrichtstitel', key: 'title', sortable: true },
  { title: 'Bearbeiter', key: 'assigneeName', sortable: true, align: 'start' },
  { title: 'Status', key: 'status', sortable: true, align: 'start' },
  { title: 'Aktionen', key: 'actions', sortable: false }
])

const formatDate = (dateString?: string) => {
  if (!dateString) return ''
  const date = new Date(dateString)
  return isNaN(date.getTime()) ? dateString : date.toLocaleString('de-DE', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// Load Functions
const loadGroups = async () => {
  try {
    const response = await fetch(GROUP_API_URL)
    if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
    groups.value = await response.json()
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

const loadHistory = async () => {
  try {
    const response = await fetch(HISTORY_API_URL)
    if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`)
    const messages = await response.json()
    historyItems.value = messages.map((message: any) => ({
      id: message.id?.toString() ?? Date.now().toString(),
      group: message.groupName ?? 'Unbekannt',
      groupId: message.groupId,
      title: message.title ?? '',
      content: message.content ?? '',
      status: message.status ?? '(keine Bestätigung)',
      sentAt: message.sentAt ?? undefined,
      errorMessage: message.errorMessage ?? undefined,
      assigneeName: message.assigneeName ?? undefined
    }))
  } catch (error) {
    console.error('Fehler beim Laden des Nachrichtenverlaufs:', error)
    alert('Fehler beim Laden des Nachrichtenverlaufs')
  }
}

const startPolling = () => {
  if (pollInterval) clearInterval(pollInterval)
  // Starte Polling alle 10 Sekunden
  pollInterval = setInterval(() => {
    loadHistory()
  }, 10000)
  console.log('Started polling for history updates')
}

const stopPolling = () => {
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
    console.log('Stopped polling')
  }
}

// Überwache activeTab und starte/stoppe Polling
watch(activeTab, (newTab) => {
  if (newTab === 'history') {
    startPolling()
  } else {
    stopPolling()
  }
})

onMounted(() => {
  loadGroups()
  loadPersonen()
  loadHistory()
})

onUnmounted(() => {
  stopPolling()
})

// Computed Properties
const currentGroupRecipients = computed(() => {
  if (!selectedGroup.value) return []
  const group = groups.value.find((g) => g.id === selectedGroup.value)
  if (!group) return []
  
  // Alle Personen aus der Gruppe anzeigen (wie in GruppenView)
  return personen.value.filter(person => 
    group.personIds.includes(person.id) && person.aktiv
  )
})

const uniqueStatusNames = computed(() => {
  const names = new Set<string>()
  historyItems.value.forEach((item) => {
    if (item.status) {
      names.add(item.status)
    }
  })
  return Array.from(names).sort()
})

const filteredHistoryItems = computed(() => {
  if (!statusFilter.value) {
    return historyItems.value
  }
  return historyItems.value.filter((item) => item.status === statusFilter.value)
})

// Methods
const onGroupSelected = () => {
  // Kann für zusätzliche Logik verwendet werden
}

const sendMessage = async () => {
  if (!selectedGroup.value || !messageTitle.value || !messageContent.value) {
    alert('Bitte füllen Sie alle Felder aus')
    return
  }

  const group = groups.value.find((g) => g.id === selectedGroup.value)
  if (!group) {
    alert('Gruppe nicht gefunden')
    return
  }

  const recipients = currentGroupRecipients.value
  
  // Überprüfe ob Empfänger mit Telegram Chat ID existieren
  const recipientsWithTgChat = recipients.filter(r => r.telegramChatId)
  if (recipientsWithTgChat.length === 0) {
    alert('Keine Empfänger mit Telegram Chat ID in dieser Gruppe')
    return
  }

  try {
    // Sende Nachricht über API
    const response = await fetch('/api/message/send', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        groupId: selectedGroup.value,
        title: messageTitle.value,
        content: messageContent.value
      })
    })

    if (!response.ok) {
      const errorData = await response.json()
      throw new Error(errorData.error || 'Fehler beim Versenden der Nachricht (1)')
    }

    const result = await response.json()

    await loadHistory()

    // Felder zurücksetzen
    messageTitle.value = ''
    messageContent.value = ''
    selectedGroup.value = null

    alert(`Nachricht erfolgreich an ${recipientsWithTgChat.length} Empfänger gesendet!`)
    console.log('API Response:', result)
  } catch (error) {
    console.error('Fehler beim Versenden der Nachricht:', error)
    alert(`Fehler: ${error instanceof Error ? error.message : 'Unbekannter Fehler'}`)
  }
}

const deleteMessage = () => {
  messageTitle.value = ''
  messageContent.value = ''
  selectedGroup.value = null
}

const deleteHistoryMessage = async (item: HistoryItem) => {
  if (!item.id || !confirm(`Möchten Sie die Nachricht "${item.title}" wirklich löschen?`)) {
    return
  }

  try {
    const response = await fetch(`${HISTORY_API_URL}/${item.id}`, {
      method: 'DELETE'
    })

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}))
      throw new Error(errorData.error || 'Fehler beim Löschen der Nachricht')
    }

    item.status = 'DELETED'
    alert('Nachricht erfolgreich gelöscht')
  } catch (error) {
    console.error('Fehler beim Löschen der Nachricht:', error)
    alert(`Fehler: ${error instanceof Error ? error.message : 'Unbekannter Fehler'}`)
  }
}

const editMessage = (item: HistoryItem) => {
  // Setze die Daten in die Felder
  selectedGroup.value = item.groupId ?? null
  messageTitle.value = item.title
  messageContent.value = item.content ?? ''
  
  // Wechsle zum send Tab
  activeTab.value = 'send'
}

const toggleStatusFilter = (name: string) => {
  statusFilter.value = statusFilter.value === name ? '' : name
}
</script>

<style scoped>
h1 {
  margin-bottom: 20px;
  color: var(--color-text, #333);
}

p {
  color: var(--color-text-secondary, #666);
}

.gap-2 {
  gap: 8px;
}
</style>
