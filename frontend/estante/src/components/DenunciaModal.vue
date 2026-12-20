<template>
  <div v-if="aberto && usuario" class="modal-overlay" @click.self="fechar">
    <div class="modal-card" role="dialog" aria-modal="true" aria-labelledby="titulo-denuncia">
      <div class="modal-header">
        <h3 id="titulo-denuncia">Denunciar usuário</h3>
        <button type="button" class="btn-close" :disabled="enviando" @click="fechar" aria-label="Fechar">
          &times;
        </button>
      </div>

      <p class="target-info">
        Você está denunciando <strong>{{ usuario.name }}</strong>
        <span v-if="usuario.username"> (@{{ usuario.username }})</span>.
      </p>

      <div v-if="enviado" class="feedback feedback-success">
        <p>Denúncia enviada para a equipe de administração. Obrigado por ajudar a manter a comunidade segura.</p>
        <div class="modal-actions">
          <button type="button" class="btn-submit" @click="fechar">Fechar</button>
        </div>
      </div>

      <form v-else @submit.prevent="enviarDenuncia" class="report-form">
        <label for="motivo-denuncia">Explique o motivo da denúncia</label>
        <textarea
          id="motivo-denuncia"
          v-model="motivo"
          rows="5"
          maxlength="2000"
          placeholder="Descreva o comportamento, conteúdo impróprio ou problema encontrado..."
          :disabled="enviando"
          required
        ></textarea>

        <div class="form-meta">
          <small>Mínimo de 10 caracteres. O relato será enviado por e-mail aos administradores.</small>
          <small>{{ motivo.length }}/2000</small>
        </div>

        <p v-if="erro" class="feedback feedback-error">{{ erro }}</p>

        <div class="modal-actions">
          <button type="button" class="btn-cancel" :disabled="enviando" @click="fechar">
            Cancelar
          </button>
          <button
            type="submit"
            class="btn-submit"
            :disabled="enviando || motivo.trim().length < 10"
          >
            {{ enviando ? 'Enviando...' : 'Enviar denúncia' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { useSocialStore } from '../stores/socialStore'

const props = defineProps({
  aberto: { type: Boolean, default: false },
  usuario: { type: Object, default: null }
})

const emit = defineEmits(['fechar'])
const socialStore = useSocialStore()

const motivo = ref('')
const enviando = ref(false)
const erro = ref('')
const enviado = ref(false)

watch(() => props.aberto, (val) => {
  if (val) {
    motivo.value = ''
    erro.value = ''
    enviado.value = false
  }
})

const fechar = () => {
  if (enviando.value) return
  emit('fechar')
}

const enviarDenuncia = async () => {
  if (!props.usuario) return
  const texto = motivo.value.trim()
  if (texto.length < 10) {
    erro.value = 'A justificativa deve ter pelo menos 10 caracteres.'
    return
  }

  enviando.value = true
  erro.value = ''
  try {
    await socialStore.denunciarUsuario(props.usuario.id, texto)
    enviado.value = true
  } catch (e) {
    erro.value = e.response?.data?.message || 'Não foi possível enviar a denúncia. Tente novamente.'
  } finally {
    enviando.value = false
  }
}

const onKeyDown = (e) => {
  if (e.key === 'Escape' && props.aberto) {
    fechar()
  }
}

onMounted(() => window.addEventListener('keydown', onKeyDown))
onBeforeUnmount(() => window.removeEventListener('keydown', onKeyDown))
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  inset: 0;
  background-color: rgba(0, 0, 0, 0.65);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  z-index: 1000;
}
.modal-card {
  width: 100%;
  max-width: 480px;
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 10px;
  padding: 1.5rem;
  color: var(--text-primary);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.35);
}
.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.75rem;
}
.modal-header h3 {
  margin: 0;
}
.btn-close {
  background: none;
  border: none;
  color: var(--text-secondary);
  font-size: 1.5rem;
  line-height: 1;
  cursor: pointer;
}
.btn-close:hover {
  color: var(--text-primary);
}
.target-info {
  margin: 0 0 1rem;
  font-size: 0.95rem;
  color: var(--text-secondary);
}
.target-info strong {
  color: var(--text-primary);
}
.report-form {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.report-form label {
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--text-primary);
}
.report-form textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 0.75rem;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background-color: var(--bg-primary);
  color: var(--text-primary);
  font-family: inherit;
  resize: vertical;
}
.report-form textarea:focus {
  outline: none;
  border-color: var(--brand-primary);
}
.form-meta {
  display: flex;
  justify-content: space-between;
  gap: 0.5rem;
  color: var(--text-muted);
  font-size: 0.78rem;
}
.feedback {
  margin: 0.25rem 0;
  font-size: 0.9rem;
}
.feedback-error {
  color: #d9534f;
}
.feedback-success {
  color: var(--brand-primary);
  line-height: 1.45;
}
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.65rem;
  margin-top: 0.75rem;
}
.btn-cancel {
  padding: 0.5rem 1rem;
  background-color: transparent;
  color: var(--text-primary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  cursor: pointer;
}
.btn-cancel:hover:not(:disabled) {
  background-color: var(--bg-tertiary);
}
.btn-submit {
  padding: 0.5rem 1.1rem;
  background-color: #d9534f;
  color: #fff;
  font-weight: bold;
  border: none;
  border-radius: 6px;
  cursor: pointer;
}
.btn-submit:hover:not(:disabled) {
  opacity: 0.9;
}
.btn-submit:disabled {
  background-color: var(--bg-tertiary);
  color: var(--text-secondary);
  cursor: not-allowed;
}
</style>