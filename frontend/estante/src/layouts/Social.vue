<template>
  <div class="social-page">
    
    <nav class="social-tabs">
      <button 
        :class="{ active: activeTab === 'feed' }" 
        @click="activeTab = 'feed'"
      >
        Atividade Recente
      </button>
      <button 
        :class="{ active: activeTab === 'friends' }" 
        @click="activeTab = 'friends'"
      >
        Meus Amigos
      </button>
      <button 
        :class="{ active: activeTab === 'discover' }" 
        @click="activeTab = 'discover'"
      >
        Encontrar Usuários
      </button>
    </nav>

    <div v-if="activeTab === 'feed'" class="tab-content feed-section">
      <div v-if="activities.length === 0" class="empty-state">
        Nenhuma atividade recente. Adicione amigos para ver o que eles estão lendo!
      </div>
      
      <div v-for="activity in activities" :key="activity.id" class="feed-card">
        <div class="feed-header">
          <img :src="activity.userAvatar || defaultAvatar" alt="Avatar" class="avatar" />
          <p class="action-text">
            <strong>{{ activity.userName }}</strong> {{ activity.action }} <strong>{{ activity.bookTitle }}</strong>
          </p>
          <div class="header-right">
            <span class="date">
              {{ activity.date }}
              <span v-if="activity.editado" class="edited-tag">(editado)</span>
            </span>

            <div
              v-if="podeApagarResenha(activity) && editandoReviewId !== activity.reviewId"
              class="owner-actions"
            >
              <button
                v-if="ehAutorResenha(activity)"
                type="button"
                class="btn-action"
                @click="iniciarEdicao(activity)"
              >
                Editar
              </button>
              <button type="button" class="btn-action btn-danger" @click="removerResenha(activity)">
                Apagar
              </button>
            </div>

            <button
              v-if="autenticacaoStore.usuario?.id != null && !ehPropriaConta(activity.actorId)"
              type="button"
              class="btn-action btn-report"
              @click="abrirDenuncia({ id: activity.actorId, name: activity.userName, username: activity.actorUsername || '' })"
            >
              Denunciar
            </button>
          </div>
        </div>

        <div class="feed-body">
          <img :src="activity.bookCover" :alt="activity.bookTitle" class="book-cover" />
          
          <div class="review-content">
            <div
              v-if="editandoReviewId !== null && editandoReviewId === activity.reviewId"
              class="edit-box"
            >
              <div class="edit-stars">
                <button
                  v-for="n in 5"
                  :key="n"
                  type="button"
                  class="star-btn"
                  :aria-label="`Avaliar com ${n} estrela(s)`"
                  @click="formEdicao.rating = n"
                  @mouseover="hoverRating = n"
                  @mouseleave="hoverRating = 0"
                >
                  <img
                    :src="starIcon"
                    alt="Estrela"
                    class="star-icon"
                    :class="{ filled: n <= (hoverRating || formEdicao.rating) }"
                  />
                </button>
              </div>

              <textarea
                v-model="formEdicao.text"
                rows="3"
                maxlength="10000"
                placeholder="Atualize sua resenha..."
              ></textarea>

              <div class="edit-actions">
                <button
                  type="button"
                  class="btn-save"
                  :disabled="!formEdicao.rating || salvandoReviewId === activity.reviewId"
                  @click="salvarEdicao(activity)"
                >
                  {{ salvandoReviewId === activity.reviewId ? 'Salvando...' : 'Salvar' }}
                </button>
                <button type="button" class="btn-cancel" @click="cancelarEdicao">
                  Cancelar
                </button>
              </div>
            </div>

            <template v-else>
              <div v-if="activity.rating > 0" class="stars">
                <img 
                  v-for="n in 5" :key="n"
                  :src="starIcon"
                  alt="Estrela"
                  class="star-icon"
                  :class="{ filled: n <= activity.rating }"
                />
              </div>
              <p v-if="activity.review" class="review-text">"{{ activity.review }}"</p>
            </template>
          </div>
        </div>
      </div>
    </div>
    <div v-else-if="activeTab === 'friends'" class="tab-content friends-section">
      <p v-if="friends.length === 0" class="empty-state">
        Você ainda não segue ninguém. Use a aba "Encontrar Usuários".
      </p>
      <div class="user-grid">
        <div v-for="friend in friends" :key="friend.id" class="user-card">
          <img :src="friend.avatar || defaultAvatar" alt="Avatar" class="avatar-large" />
          <h4>{{ friend.name }}</h4>
          <span class="stats">@{{ friend.username }}</span>
          <button class="btn-remove" @click="removeFriend(friend.id)">Deixar de seguir</button>
          <button
            type="button"
            class="btn-report-card"
            @click="abrirDenuncia(friend)"
          >
            Denunciar
          </button>
        </div>
      </div>
    </div>
    <div v-else-if="activeTab === 'discover'" class="tab-content discover-section">
      <div class="search-bar">
        <input type="text" placeholder="Buscar por nome ou usuário..." v-model="busca" @keyup.enter="pesquisar" />
        <button class="btn-search" @click="pesquisar">Buscar</button>
      </div>
      <p v-if="busca.trim().length >= 2 && suggestedUsers.length === 0" class="empty-state">
        Nenhum usuário encontrado.
      </p>
      <div class="user-grid">
        <div v-for="user in suggestedUsers" :key="user.id" class="user-card">
          <img :src="user.avatar || defaultAvatar" alt="Avatar" class="avatar-large" />
          <h4>{{ user.name }}</h4>
          <span class="stats">@{{ user.username }}</span>
          <button v-if="!social.estaSeguindo(user.id)" class="btn-add" @click="addFriend(user)">Seguir</button>
          <button v-else class="btn-remove" @click="removeFriend(user.id)">Deixar de seguir</button>
          <button
            v-if="!ehPropriaConta(user.id)"
            type="button"
            class="btn-report-card"
            @click="abrirDenuncia(user)"
          >
            Denunciar
          </button>
        </div>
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
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import starIcon from '../assets/starIcon.png'
import defaultAvatar from '../assets/user_black.png'
import { useSocialStore } from '../stores/socialStore'
import { useAutenticacaoStore } from '../stores/autenticacaoStore'
import DenunciaModal from '../components/DenunciaModal.vue'

const social = useSocialStore()
const autenticacaoStore = useAutenticacaoStore()
const activeTab = ref('feed')
const busca = ref('')
const activities = computed(() => social.feed)
const friends = computed(() => social.friends)
const suggestedUsers = computed(() => social.resultadosBusca)

const editandoReviewId = ref(null)
const salvandoReviewId = ref(null)
const hoverRating = ref(0)
const formEdicao = ref({ rating: 0, text: '' })

const ehAutorResenha = (activity) => {
  return autenticacaoStore.usuario?.id != null
    && autenticacaoStore.usuario.id === activity.actorId
}

const podeApagarResenha = (activity) => {
  return activity.type === 'REVIEW_PUBLISHED'
    && activity.reviewId != null
    && (ehAutorResenha(activity) || autenticacaoStore.isAdmin)
}

const iniciarEdicao = (activity) => {
  editandoReviewId.value = activity.reviewId
  hoverRating.value = 0
  formEdicao.value = {
    rating: activity.rating,
    text: activity.review || ''
  }
}

const cancelarEdicao = () => {
  editandoReviewId.value = null
  hoverRating.value = 0
  formEdicao.value = { rating: 0, text: '' }
}

const salvarEdicao = async (activity) => {
  if (!formEdicao.value.rating) return
  salvandoReviewId.value = activity.reviewId
  try {
    await social.editarResenha(activity.reviewId, {
      rating: formEdicao.value.rating,
      text: formEdicao.value.text,
      containsSpoilers: activity.containsSpoilers
    })
    cancelarEdicao()
  } catch (e) {
    alert(e.response?.data?.message || 'Não foi possível editar a resenha.')
  } finally {
    salvandoReviewId.value = null
  }
}

const removerResenha = async (activity) => {
  if (!window.confirm('Tem certeza que deseja apagar esta resenha? Os comentários dela também serão removidos.')) {
    return
  }
  try {
    await social.apagarResenha(activity.reviewId)
    if (editandoReviewId.value === activity.reviewId) cancelarEdicao()
  } catch (e) {
    alert(e.response?.data?.message || 'Não foi possível apagar a resenha.')
  }
}

watch(() => autenticacaoStore.usuario?.id, (id) => {
  if (id) social.carregarAmigos()
}, { immediate: true })

onMounted(() => social.carregarFeed())

watch(activeTab, (aba) => {
  if (aba === 'feed') social.carregarFeed()
})

const executar = async (acao) => {
  try {
    await acao()
  } catch (e) {
    alert(e.response?.data?.message || 'Algo deu errado. Tente novamente.')
  }
}
const pesquisar = () => executar(() => social.buscarUsuarios(busca.value))
const addFriend = (user) => executar(() => social.seguir(user))
const removeFriend = (id) => executar(() => social.deixarDeSeguir(id))

let timeout
watch(busca, () => {
  clearTimeout(timeout)
  timeout = setTimeout(pesquisar, 500)
})
onBeforeUnmount(() => clearTimeout(timeout))

const usuarioDenuncia = ref(null)

const ehPropriaConta = (userId) => {
  return autenticacaoStore.usuario?.id != null
    && autenticacaoStore.usuario.id === userId
}

const abrirDenuncia = (user) => {
  usuarioDenuncia.value = user
}
</script>

<style scoped>
.social-page {
  max-width: 800px;
  margin: 0 auto;
  padding: 2rem 1rem;
}
.social-tabs {
  display: flex;
  gap: 1.5rem;
  border-bottom: 1px solid var(--border-color, #333);
  margin-bottom: 2rem;
}
.social-tabs button {
  background: none;
  border: none;
  color: var(--text-secondary, #888);
  font-size: 1.1rem;
  font-weight: bold;
  padding: 0.5rem 0;
  cursor: pointer;
  position: relative;
}
.social-tabs button:hover {
  color: var(--text-primary, #fff);
}
.social-tabs button.active {
  color: var(--brand-primary, #3fc43f);
}
.social-tabs button.active::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 2px;
  background-color: var(--brand-primary, #3fc43f);
}
.feed-section {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}
.feed-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 1rem;
  border-bottom: 1px solid var(--border-color, #333);
  padding-bottom: 1rem;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
}
.action-text {
  flex-grow: 1;
  color: var(--text-secondary, #bbb);
  font-size: 0.95rem;
  margin: 0;
}
.action-text strong {
  color: var(--text-primary, #fff);
}
.date {
  font-size: 0.8rem;
  color: #666;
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
.feed-body {
  display: flex;
  gap: 1.5rem;
}
.book-cover {
  width: 80px;
  border-radius: 4px;
  object-fit: cover;
}
.review-content {
  flex-grow: 1;
}
.stars {
  display: flex;
  gap: 2px;
  margin-bottom: 0.5rem;
}
.star-icon {
  width: 20px;
  height: 20px;
  filter: grayscale(100%) opacity(30%);
}
.star-icon.filled {
  filter: grayscale(0%) opacity(100%);
}
.review-text {
  color: var(--text-primary, #ddd);
  font-style: italic;
  line-height: 1.5;
  margin: 0;
  white-space: pre-wrap;
}
.edit-box textarea {
  width: 100%;
  box-sizing: border-box;
  margin-top: 0.5rem;
  padding: 10px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background-color: var(--bg-primary);
  color: var(--text-primary);
  font-family: inherit;
  resize: vertical;
}
.edit-stars {
  display: flex;
  gap: 4px;
}
.star-btn {
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  display: flex;
  transition: transform 0.1s;
}
.star-btn:hover {
  transform: scale(1.1);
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
.user-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 1.5rem;
}
.user-card, .feed-card {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 1.5rem;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
}
.avatar-large {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  object-fit: cover;
}
.user-card h4 {
  margin: 0;
  color: var(--text-primary);
}
.stats {
  font-size: 0.85rem;
  color: var(--text-secondary, #888);
}
.btn-remove, .btn-add {
  margin-top: 10px;
  padding: 0.5rem 1rem;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-weight: bold;
  width: 100%;
}
.btn-remove {
  background-color: transparent;
  border: 1px solid #d9534f;
  color: #d9534f;
}
.btn-remove:hover {
  background-color: #d9534f;
  color: #fff;
}
.btn-add {
  background-color: var(--brand-primary, #3fc43f);
  color: #111;
}
.search-bar {
  display: flex;
  gap: 1rem;
  margin-bottom: 2rem;
}
.search-bar input {
  flex-grow: 1;
  padding: 0.8rem;
  border-radius: 4px;
  border: 1px solid var(--border-color);
  background-color: var(--bg-primary);
  color: var(--text-primary);
}
.btn-search {
  padding: 0 1.5rem;
  background-color: var(--brand-primary);
  color: #111;
  font-weight: bold;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  transition: background-color 0.2s;
}
.btn-search:hover {
  background-color: var(--brand-hover);
}
.btn-action.btn-report {
  border-color: #e0a800;
  color: #e0a800;
}
.btn-action.btn-report:hover {
  background-color: #e0a800;
  color: #111;
}
.btn-report-card {
  margin-top: 6px;
  padding: 0.45rem 1rem;
  border: 1px solid #e0a800;
  background-color: transparent;
  color: #e0a800;
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.85rem;
  font-weight: 600;
  width: 100%;
}
.btn-report-card:hover {
  background-color: #e0a800;
  color: #111;
}
</style>