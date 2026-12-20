<template>
  <div class="page-container">
    <div class="perfil-card">
      <div class="perfil-header">
        <div class="avatar-wrapper" @click="abrirSeletor" title="Clique para alterar a foto">
          <img :src="previewSrc" alt="Avatar" class="avatar-img" />
        </div>
        <div class="perfil-title">
          <h2>Configurações da Conta</h2>
          <p>Gerencie seus dados e sua presença na Estante.</p>
        </div>
      </div>

      <form @submit.prevent="salvarAlteracoes" class="perfil-form">
        <div class="input-group">
          <label for="nome">Nome de Exibição</label>
          <input type="text" id="nome" v-model="perfilEdit.nome" required />
        </div>

        <div class="input-group">
          <label>Foto de Perfil</label>
          <div
            class="dropzone"
            :class="{ dragging: isDragging }"
            role="button"
            tabindex="0"
            @click="abrirSeletor"
            @keydown.enter.prevent="abrirSeletor"
            @keydown.space.prevent="abrirSeletor"
            @dragenter.prevent="isDragging = true"
            @dragover.prevent="isDragging = true"
            @dragleave="onDragLeave"
            @drop.prevent="onDrop"
          >
            <input
              ref="fileInput"
              type="file"
              accept="image/jpeg,image/png,image/webp,image/gif"
              hidden
              @change="onFileChange"
            />
            <p class="dropzone-main">
              <strong>Clique para escolher</strong>, arraste uma imagem aqui ou pressione <kbd>Ctrl+V</kbd>
            </p>
            <small>JPG, PNG, WebP ou GIF (máx. 5 MB)</small>
          </div>

          <div class="avatar-meta">
            <span v-if="arquivoAvatar" class="status-hint">
              Nova foto selecionada ({{ arquivoAvatar.name || 'imagem colada' }}) — clique em Salvar Alterações para confirmar.
            </span>
            <span v-else-if="removerAvatarPendente" class="status-hint">
              Foto atual será removida ao salvar.
            </span>

            <div class="avatar-actions">
              <button
                v-if="arquivoAvatar"
                type="button"
                class="btn-link"
                @click="descartarFotoNova"
              >
                Descartar nova foto
              </button>
              <button
                v-else-if="removerAvatarPendente"
                type="button"
                class="btn-link"
                @click="removerAvatarPendente = false"
              >
                Desfazer remoção
              </button>
              <button
                v-else-if="perfilEdit.avatar"
                type="button"
                class="btn-link btn-link-danger"
                @click="marcarRemocaoAvatar"
              >
                Remover foto
              </button>
            </div>
          </div>

          <p v-if="erroMensagem" class="feedback feedback-error">{{ erroMensagem }}</p>
          <p v-if="sucessoMensagem" class="feedback feedback-success">{{ sucessoMensagem }}</p>
        </div>

        <div class="input-group">
          <label for="bio">Biografia</label>
          <textarea
            id="bio"
            v-model="perfilEdit.bio"
            rows="4"
            placeholder="Fale um pouco sobre você e suas leituras favoritas..."
          ></textarea>
        </div>

        <div class="actions">
          <button type="submit" class="btn-salvar" :disabled="salvando">
            {{ salvando ? 'Salvando...' : 'Salvar Alterações' }}
          </button>
          <button type="button" class="btn-sair" @click="fazerLogout">Sair da Conta</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useAutenticacaoStore } from '../stores/autenticacaoStore'
import defaultAvatar from '../assets/user_black.png'

const MAX_FILE_SIZE = 5 * 1024 * 1024
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif']

const router = useRouter()
const autenticacaoStore = useAutenticacaoStore()

const perfilEdit = ref({ nome: '', avatar: '', bio: '' })
const fileInput = ref(null)
const arquivoAvatar = ref(null)
const previewLocal = ref('')
const removerAvatarPendente = ref(false)
const isDragging = ref(false)
const salvando = ref(false)
const erroMensagem = ref('')
const sucessoMensagem = ref('')

const previewSrc = computed(() => {
  if (previewLocal.value) return previewLocal.value
  if (removerAvatarPendente.value) return defaultAvatar
  return perfilEdit.value.avatar || defaultAvatar
})

watch(() => autenticacaoStore.usuario, (u) => {
  if (u) {
    perfilEdit.value = {
      nome: u.nome || '',
      avatar: u.avatar || '',
      bio: u.bio || ''
    }
  }
}, { immediate: true })

const limparPreviewLocal = () => {
  if (previewLocal.value) {
    URL.revokeObjectURL(previewLocal.value)
    previewLocal.value = ''
  }
  arquivoAvatar.value = null
}

const selecionarArquivo = (file) => {
  erroMensagem.value = ''
  sucessoMensagem.value = ''

  if (!file) return

  if (!ALLOWED_TYPES.includes(file.type)) {
    erroMensagem.value = 'Formato inválido. Escolha uma imagem JPG, PNG, WebP ou GIF.'
    return
  }

  if (file.size > MAX_FILE_SIZE) {
    erroMensagem.value = 'A imagem deve ter no máximo 5 MB.'
    return
  }

  limparPreviewLocal()
  removerAvatarPendente.value = false
  arquivoAvatar.value = file
  previewLocal.value = URL.createObjectURL(file)
}

const abrirSeletor = () => {
  fileInput.value?.click()
}

const onFileChange = (e) => {
  const file = e.target.files?.[0]
  selecionarArquivo(file)
  e.target.value = ''
}

const onDragLeave = (e) => {
  if (!e.currentTarget.contains(e.relatedTarget)) {
    isDragging.value = false
  }
}

const onDrop = (e) => {
  isDragging.value = false
  const file = e.dataTransfer?.files?.[0]
  if (!file) {
    erroMensagem.value = 'Solte um arquivo de imagem válido (JPG, PNG, WebP ou GIF).'
    return
  }
  selecionarArquivo(file)
}

const onPaste = (e) => {
  const items = e.clipboardData?.items
  if (!items) return

  for (const item of items) {
    if (item.kind === 'file' && item.type.startsWith('image/')) {
      const file = item.getAsFile()
      if (file) {
        e.preventDefault()
        selecionarArquivo(file)
        return
      }
    }
  }
}

const descartarFotoNova = () => {
  limparPreviewLocal()
  erroMensagem.value = ''
}

const marcarRemocaoAvatar = () => {
  limparPreviewLocal()
  removerAvatarPendente.value = true
  erroMensagem.value = ''
  sucessoMensagem.value = ''
}

const salvarAlteracoes = async () => {
  salvando.value = true
  erroMensagem.value = ''
  sucessoMensagem.value = ''
  try {
    await autenticacaoStore.atualizarPerfil({
      nome: perfilEdit.value.nome,
      bio: perfilEdit.value.bio
    })

    if (arquivoAvatar.value) {
      await autenticacaoStore.uploadAvatar(arquivoAvatar.value)
      limparPreviewLocal()
    } else if (removerAvatarPendente.value) {
      await autenticacaoStore.removerAvatar()
      removerAvatarPendente.value = false
    }

    sucessoMensagem.value = 'Perfil atualizado com sucesso!'
  } catch (e) {
    erroMensagem.value = e.response?.data?.message || 'Não foi possível salvar as alterações.'
  } finally {
    salvando.value = false
  }
}

const fazerLogout = () => {
  autenticacaoStore.logout()
  router.push('/login')
}

onMounted(() => {
  window.addEventListener('paste', onPaste)
})

onBeforeUnmount(() => {
  window.removeEventListener('paste', onPaste)
  limparPreviewLocal()
})
</script>

<style scoped>
.page-container {
  display: flex;
  justify-content: center;
  padding: 3rem 2rem;
  min-height: calc(100vh - 100px);
}
.perfil-card {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 2.5rem;
  width: 100%;
  max-width: 600px;
  box-shadow: var(--shadow-sm);
}
.perfil-header {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  margin-bottom: 2.5rem;
  border-bottom: 1px solid var(--border-color);
  padding-bottom: 1.5rem;
}
.avatar-wrapper {
  width: 90px;
  height: 90px;
  flex-shrink: 0;
  border-radius: 50%;
  overflow: hidden;
  background-color: var(--bg-tertiary);
  border: 2px solid var(--brand-primary);
  display: flex;
  justify-content: center;
  align-items: center;
  cursor: pointer;
}
.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.perfil-title h2 {
  margin: 0 0 0.4rem 0;
  color: var(--text-primary);
}
.perfil-title p {
  margin: 0;
  color: var(--text-secondary);
  font-size: 0.95rem;
}
.perfil-form {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}
.input-group {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.input-group label {
  color: var(--text-primary);
  font-weight: 600;
  font-size: 0.95rem;
}
.input-group small {
  color: var(--text-muted);
  font-size: 0.8rem;
}
.dropzone {
  border: 2px dashed var(--border-color);
  border-radius: 8px;
  padding: 1.25rem 1rem;
  text-align: center;
  background-color: var(--bg-primary);
  cursor: pointer;
  transition: border-color 0.2s, background-color 0.2s;
}
.dropzone:hover,
.dropzone.dragging,
.dropzone:focus-visible {
  outline: none;
  border-color: var(--brand-primary);
  background-color: var(--bg-tertiary);
}
.dropzone-main {
  margin: 0 0 0.35rem;
  color: var(--text-primary);
  font-size: 0.92rem;
}
.dropzone kbd {
  padding: 0.1rem 0.35rem;
  font-size: 0.8rem;
  border: 1px solid var(--border-color);
  border-radius: 4px;
  background-color: var(--bg-secondary);
}
.avatar-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.75rem;
  flex-wrap: wrap;
}
.status-hint {
  font-size: 0.82rem;
  color: var(--text-secondary);
}
.avatar-actions {
  display: flex;
  gap: 0.75rem;
  margin-left: auto;
}
.btn-link {
  background: none;
  border: none;
  padding: 0;
  font-size: 0.85rem;
  color: var(--brand-primary);
  cursor: pointer;
  text-decoration: underline;
}
.btn-link-danger {
  color: #d9534f;
}
.feedback {
  margin: 0;
  font-size: 0.88rem;
}
.feedback-error {
  color: #d9534f;
}
.feedback-success {
  color: var(--brand-primary);
}
input, textarea {
  padding: 0.8rem;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background-color: var(--bg-primary);
  color: var(--text-primary);
  font-family: inherit;
  transition: border-color 0.2s;
}
input:focus, textarea:focus {
  outline: none;
  border-color: var(--brand-primary);
}
.actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 1rem;
}
.btn-salvar {
  padding: 0.8rem 1.5rem;
  background-color: var(--brand-primary);
  color: #ffffff;
  font-weight: bold;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.btn-salvar:hover:not(:disabled) {
  background-color: var(--brand-hover);
  transform: translateY(-2px);
}
.btn-salvar:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.btn-sair {
  background: none;
  border: 1px solid #d9534f;
  color: #d9534f;
  padding: 0.7rem 1.2rem;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 600;
  transition: all 0.2s ease;
}
.btn-sair:hover {
  background-color: #d9534f;
  color: #ffffff;
}
</style>