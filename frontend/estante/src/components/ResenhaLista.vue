<template>
  <div class="review-list">
    <h3>Avaliações da Comunidade</h3>

    <div v-if="reviews.length === 0" class="empty-state">
      <p>Nenhuma resenha ainda. Seja o primeiro a avaliar!</p>
    </div>

    <div v-for="review in reviews" :key="review.id" class="review-card">
      <div class="review-header">
        <div class="user-info">
          <img
            :src="review.avatar || defaultAvatar"
            alt="Avatar do usuário"
            class="user-avatar"
          />
          <strong>{{ review.user }}</strong>
        </div>

        <div class="header-right">
          <span class="date">
            {{ review.date }}
            <span v-if="review.editado" class="edited-tag">(editado)</span>
          </span>

          <div v-if="podeApagar(review.userId) && editandoResenhaId !== review.id" class="owner-actions">
            <button
              v-if="ehAutor(review.userId)"
              type="button"
              class="btn-action"
              @click="iniciarEdicaoResenha(review)"
            >
              Editar
            </button>
            <button type="button" class="btn-action btn-danger" @click="removerResenha(review)">
              Apagar
            </button>
          </div>

          <button
            v-if="autenticacaoStore.isAuthenticated && !ehAutor(review.userId)"
            type="button"
            class="btn-action btn-report"
            @click="abrirDenuncia(review.userId, review.user)"
          >
            Denunciar
          </button>
        </div>
      </div>

      <div v-if="editandoResenhaId === review.id" class="edit-box">
        <div class="edit-stars">
          <button
            v-for="star in 5"
            :key="star"
            type="button"
            class="star-btn"
            :class="{ filled: star <= (hoverRating || formEdicaoResenha.rating) }"
            :aria-label="`Avaliar com ${star} estrela(s)`"
            @click="formEdicaoResenha.rating = star"
            @mouseover="hoverRating = star"
            @mouseleave="hoverRating = 0"
          >
            ★
          </button>
        </div>

        <textarea
          v-model="formEdicaoResenha.text"
          rows="4"
          maxlength="10000"
          placeholder="Atualize sua resenha..."
        ></textarea>

        <div class="edit-actions">
          <button
            type="button"
            class="btn-save"
            :disabled="!formEdicaoResenha.rating || salvandoResenhaId === review.id"
            @click="salvarEdicaoResenha(review)"
          >
            {{ salvandoResenhaId === review.id ? 'Salvando...' : 'Salvar' }}
          </button>
          <button type="button" class="btn-cancel" @click="cancelarEdicaoResenha">
            Cancelar
          </button>
        </div>
      </div>

      <template v-else>
        <div class="review-rating">
          <span v-for="star in 5" :key="star" :class="{ filled: star <= review.rating }">
            ★
          </span>
        </div>

        <p v-if="review.text" class="review-text">{{ review.text }}</p>
      </template>

      <div class="comments-footer">
        <button
          type="button"
          class="btn-toggle-comments"
          @click="toggleComentarios(review.id)"
        >
          {{ comentariosAbertos[review.id] ? 'Ocultar comentários' : 'Comentários' }}
          <span v-if="reviewStore.comentariosPorResenha[review.id]">
            ({{ reviewStore.comentariosPorResenha[review.id].length }})
          </span>
        </button>
      </div>

      <div v-if="comentariosAbertos[review.id]" class="comments-section">
        <p v-if="carregandoComentarios[review.id]" class="empty-state small">
          Carregando comentários...
        </p>

        <template v-else>
          <p
            v-if="comentariosDaResenha(review.id).length === 0"
            class="empty-state small"
          >
            Nenhum comentário ainda.
          </p>

          <div
            v-for="comentario in comentariosDaResenha(review.id)"
            :key="comentario.id"
            class="comment-item"
          >
            <div class="comment-header">
              <div class="user-info">
                <img
                  :src="comentario.avatar || defaultAvatar"
                  alt="Avatar do usuário"
                  class="comment-avatar"
                />
                <strong>{{ comentario.user }}</strong>
              </div>

              <div class="header-right">
                <span class="date">
                  {{ comentario.date }}
                  <span v-if="comentario.editado" class="edited-tag">(editado)</span>
                </span>

                <div
                  v-if="podeApagar(comentario.userId) && editandoComentarioId !== comentario.id"
                  class="owner-actions"
                >
                  <button
                    v-if="ehAutor(comentario.userId)"
                    type="button"
                    class="btn-action"
                    @click="iniciarEdicaoComentario(comentario)"
                  >
                    Editar
                  </button>
                  <button
                    type="button"
                    class="btn-action btn-danger"
                    @click="removerComentario(review.id, comentario)"
                  >
                    Apagar
                  </button>
                </div>

                <button
                  v-if="autenticacaoStore.isAuthenticated && !ehAutor(comentario.userId)"
                  type="button"
                  class="btn-action btn-report"
                  @click="abrirDenuncia(comentario.userId, comentario.user)"
                >
                  Denunciar
                </button>
              </div>
            </div>

            <div v-if="editandoComentarioId === comentario.id" class="edit-box">
              <textarea
                v-model="textoEdicaoComentario"
                rows="2"
                maxlength="1000"
                placeholder="Atualize seu comentário..."
              ></textarea>

              <div class="edit-actions">
                <button
                  type="button"
                  class="btn-save"
                  :disabled="!textoEdicaoComentario.trim() || salvandoComentarioId === comentario.id"
                  @click="salvarEdicaoComentario(review.id, comentario)"
                >
                  {{ salvandoComentarioId === comentario.id ? 'Salvando...' : 'Salvar' }}
                </button>
                <button type="button" class="btn-cancel" @click="cancelarEdicaoComentario">
                  Cancelar
                </button>
              </div>
            </div>

            <p v-else class="comment-text">{{ comentario.text }}</p>
          </div>
        </template>

        <div v-if="autenticacaoStore.isAuthenticated" class="new-comment-form">
          <textarea
            v-model="novoComentarioTexto[review.id]"
            rows="2"
            maxlength="1000"
            placeholder="Escreva um comentário..."
          ></textarea>
          <button
            type="button"
            class="btn-save"
            :disabled="!(novoComentarioTexto[review.id] || '').trim() || enviandoComentario[review.id]"
            @click="enviarComentario(review.id)"
          >
            {{ enviandoComentario[review.id] ? 'Enviando...' : 'Comentar' }}
          </button>
        </div>
        <p v-else class="login-hint">
          <router-link to="/login">Entre na sua conta</router-link> para comentar.
        </p>
      </div>
    </div>

    <DenunciaModal
      :aberto="!!usuarioDenuncia"
      :usuario="usuarioDenuncia"
      @fechar="usuarioDenuncia = null"
    />
  </div>
</template>

<script setup>
import { ref } from 'vue'
import defaultAvatar from '../assets/user_black.png'
import { useReviewStore } from '../stores/resenhaStore'
import { useAutenticacaoStore } from '../stores/autenticacaoStore'
import DenunciaModal from './DenunciaModal.vue'

defineProps({
  reviews: {
    type: Array,
    required: true
  }
})

const reviewStore = useReviewStore()
const autenticacaoStore = useAutenticacaoStore()

const ehAutor = (userId) => {
  return autenticacaoStore.usuario?.id != null && autenticacaoStore.usuario.id === userId
}

const podeApagar = (userId) => ehAutor(userId) || autenticacaoStore.isAdmin

const editandoResenhaId = ref(null)
const salvandoResenhaId = ref(null)
const hoverRating = ref(0)
const formEdicaoResenha = ref({ rating: 0, text: '' })

const iniciarEdicaoResenha = (review) => {
  editandoResenhaId.value = review.id
  hoverRating.value = 0
  formEdicaoResenha.value = {
    rating: review.rating,
    text: review.text || ''
  }
}

const cancelarEdicaoResenha = () => {
  editandoResenhaId.value = null
  hoverRating.value = 0
  formEdicaoResenha.value = { rating: 0, text: '' }
}

const salvarEdicaoResenha = async (review) => {
  if (!formEdicaoResenha.value.rating) return
  salvandoResenhaId.value = review.id
  try {
    await reviewStore.editarResenha(review.livroId, review.id, {
      rating: formEdicaoResenha.value.rating,
      text: formEdicaoResenha.value.text,
      containsSpoilers: review.containsSpoilers
    })
    cancelarEdicaoResenha()
  } catch (e) {
    alert(e.response?.data?.message || 'Não foi possível editar a resenha.')
  } finally {
    salvandoResenhaId.value = null
  }
}

const removerResenha = async (review) => {
  if (!window.confirm('Tem certeza que deseja apagar esta resenha? Os comentários dela também serão removidos.')) {
    return
  }
  try {
    await reviewStore.apagarResenha(review.livroId, review.id)
    if (editandoResenhaId.value === review.id) cancelarEdicaoResenha()
  } catch (e) {
    alert(e.response?.data?.message || 'Não foi possível apagar a resenha.')
  }
}

const comentariosAbertos = ref({})
const carregandoComentarios = ref({})
const novoComentarioTexto = ref({})
const enviandoComentario = ref({})
const editandoComentarioId = ref(null)
const salvandoComentarioId = ref(null)
const textoEdicaoComentario = ref('')

const comentariosDaResenha = (reviewId) => {
  return reviewStore.comentariosPorResenha[reviewId] ?? []
}

const toggleComentarios = async (reviewId) => {
  const vaiAbrir = !comentariosAbertos.value[reviewId]
  comentariosAbertos.value[reviewId] = vaiAbrir

  if (vaiAbrir && !reviewStore.comentariosPorResenha[reviewId]) {
    carregandoComentarios.value[reviewId] = true
    try {
      await reviewStore.carregarComentarios(reviewId)
    } catch (e) {
      alert(e.response?.data?.message || 'Não foi possível carregar os comentários.')
    } finally {
      carregandoComentarios.value[reviewId] = false
    }
  }
}

const enviarComentario = async (reviewId) => {
  const texto = (novoComentarioTexto.value[reviewId] || '').trim()
  if (!texto) return

  enviandoComentario.value[reviewId] = true
  try {
    await reviewStore.adicionarComentario(reviewId, texto)
    novoComentarioTexto.value[reviewId] = ''
  } catch (e) {
    alert(e.response?.data?.message || 'Não foi possível publicar o comentário.')
  } finally {
    enviandoComentario.value[reviewId] = false
  }
}

const iniciarEdicaoComentario = (comentario) => {
  editandoComentarioId.value = comentario.id
  textoEdicaoComentario.value = comentario.text
}

const cancelarEdicaoComentario = () => {
  editandoComentarioId.value = null
  textoEdicaoComentario.value = ''
}

const salvarEdicaoComentario = async (reviewId, comentario) => {
  const texto = textoEdicaoComentario.value.trim()
  if (!texto) return

  salvandoComentarioId.value = comentario.id
  try {
    await reviewStore.editarComentario(reviewId, comentario.id, texto)
    cancelarEdicaoComentario()
  } catch (e) {
    alert(e.response?.data?.message || 'Não foi possível editar o comentário.')
  } finally {
    salvandoComentarioId.value = null
  }
}

const removerComentario = async (reviewId, comentario) => {
  if (!window.confirm('Tem certeza que deseja apagar este comentário?')) return

  try {
    await reviewStore.apagarComentario(reviewId, comentario.id)
    if (editandoComentarioId.value === comentario.id) cancelarEdicaoComentario()
  } catch (e) {
    alert(e.response?.data?.message || 'Não foi possível apagar o comentário.')
  }
}

const usuarioDenuncia = ref(null)

const abrirDenuncia = (userId, name) => {
  usuarioDenuncia.value = { id: userId, name, username: '' }
}
</script>

<style scoped>
h3 {
  color: var(--text-primary);
  margin-bottom: 1rem;
}
.empty-state {
  color: var(--text-muted);
  font-style: italic;
}
.empty-state.small {
  font-size: 0.9rem;
  margin: 0.25rem 0 0.75rem;
}
.review-card {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  padding: 1.5rem;
  margin-bottom: 15px;
  border-radius: 8px;
}
.review-header,
.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  color: var(--text-primary);
  margin-bottom: 0.8rem;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
}
.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  background-color: #e9ecef;
  padding: 2px;
  border: 1px solid var(--border-color);
}
.comment-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
  background-color: #e9ecef;
  padding: 2px;
  border: 1px solid var(--border-color);
}
.date {
  font-size: 0.85rem;
  color: var(--text-muted);
}
.edited-tag {
  font-style: italic;
  margin-left: 4px;
}
.owner-actions {
  display: flex;
  gap: 6px;
}
.btn-action {
  padding: 0.25rem 0.65rem;
  font-size: 0.8rem;
  border-radius: 4px;
  border: 1px solid var(--border-color);
  background-color: transparent;
  color: var(--text-primary);
  cursor: pointer;
  transition: background-color 0.2s, color 0.2s;
}
.btn-action:hover {
  background-color: var(--bg-tertiary);
}
.btn-action.btn-danger {
  border-color: #d9534f;
  color: #d9534f;
}
.btn-action.btn-danger:hover {
  background-color: #d9534f;
  color: #fff;
}
.review-rating span {
  color: var(--border-color);
  font-size: 1.2rem;
}
.review-rating span.filled {
  color: #ffd700;
}
.review-text {
  margin-top: 10px;
  line-height: 1.5;
  color: var(--text-secondary);
  white-space: pre-wrap;
}
.edit-box {
  margin-top: 0.5rem;
}
.edit-stars {
  display: flex;
  gap: 4px;
  margin-bottom: 0.5rem;
}
.star-btn {
  background: none;
  border: none;
  padding: 0;
  font-size: 1.4rem;
  color: var(--border-color);
  cursor: pointer;
  transition: transform 0.1s, color 0.15s;
}
.star-btn:hover {
  transform: scale(1.1);
}
.star-btn.filled {
  color: #ffd700;
}
textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 10px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background-color: var(--bg-primary);
  color: var(--text-primary);
  font-family: inherit;
  resize: vertical;
}
.edit-actions {
  display: flex;
  gap: 8px;
  margin-top: 0.6rem;
}
.btn-save {
  padding: 0.45rem 1rem;
  background-color: var(--brand-primary);
  color: #111;
  font-weight: bold;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.2s;
}
.btn-save:hover:not(:disabled) {
  background-color: var(--brand-hover);
}
.btn-save:disabled {
  background-color: var(--bg-tertiary);
  color: var(--text-secondary);
  cursor: not-allowed;
}
.btn-cancel {
  padding: 0.45rem 1rem;
  background-color: transparent;
  color: var(--text-primary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  cursor: pointer;
}
.btn-cancel:hover {
  background-color: var(--bg-tertiary);
}
.comments-footer {
  margin-top: 1rem;
  padding-top: 0.75rem;
  border-top: 1px solid var(--border-color);
}
.btn-toggle-comments {
  background: none;
  border: none;
  padding: 0;
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--brand-primary);
  cursor: pointer;
}
.btn-toggle-comments:hover {
  text-decoration: underline;
}
.comments-section {
  margin-top: 1rem;
  padding-left: 1rem;
  border-left: 2px solid var(--border-color);
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}
.comment-item {
  background-color: var(--bg-primary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  padding: 0.85rem;
}
.comment-text {
  margin: 0.25rem 0 0;
  font-size: 0.95rem;
  line-height: 1.45;
  color: var(--text-secondary);
  white-space: pre-wrap;
}
.new-comment-form {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
  margin-top: 0.25rem;
}
.login-hint {
  font-size: 0.88rem;
  color: var(--text-muted);
  margin: 0.25rem 0 0;
}
.login-hint a {
  color: var(--brand-primary);
  font-weight: 600;
  text-decoration: none;
}
.login-hint a:hover {
  text-decoration: underline;
}
.btn-action.btn-report {
  border-color: #e0a800;
  color: #e0a800;
}
.btn-action.btn-report:hover {
  background-color: #e0a800;
  color: #111;
}
</style>