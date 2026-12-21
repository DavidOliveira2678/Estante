<template>
  <div class="admin-page">
    <header class="admin-header">
      <h1>Painel Administrativo</h1>
      <p>Gerencie contas, fotos de perfil, resenhas e administradores.</p>
    </header>

    <nav class="admin-tabs">
      <button :class="{ active: activeTab === 'users' }" @click="activeTab = 'users'">
        Usuários
      </button>
      <button :class="{ active: activeTab === 'reviews' }" @click="activeTab = 'reviews'">
        Resenhas
      </button>
      <button :class="{ active: activeTab === 'new-admin' }" @click="activeTab = 'new-admin'">
        Novo Admin
      </button>
    </nav>

    <div v-if="feedback.text" class="feedback" :class="feedback.type">
      {{ feedback.text }}
    </div>

    <section v-if="activeTab === 'users'" class="tab-content">
      <div class="search-bar">
        <input
          v-model="busca"
          type="text"
          placeholder="Buscar por nome, @username ou e-mail..."
          @keyup.enter="buscarUsuarios(0)"
        />
        <button class="btn-primary" @click="buscarUsuarios(0)">Buscar</button>
      </div>

      <p v-if="carregando" class="empty-state">Carregando usuários...</p>
      <p v-else-if="adminStore.usuarios.length === 0" class="empty-state">
        Nenhum usuário encontrado.
      </p>

      <div v-else class="items-list">
        <div v-for="user in adminStore.usuarios" :key="user.id" class="card-row">
          <div class="user-main">
            <img :src="user.avatarUrl || defaultAvatar" alt="Avatar" class="avatar" />
            <div class="user-meta">
              <div class="user-title">
                <strong>{{ user.displayName || user.username }}</strong>
                <span class="badge" :class="user.role === 'ADMIN' ? 'badge-admin' : 'badge-user'">
                  {{ user.role }}
                </span>
                <span class="badge" :class="user.enabled ? 'badge-active' : 'badge-disabled'">
                  {{ user.enabled ? 'Ativa' : 'Desativada' }}
                </span>
              </div>
              <span class="sub">@{{ user.username }} &bull; {{ user.email }}</span>
            </div>
          </div>

          <div class="actions">
            <button
              v-if="user.avatarUrl"
              type="button"
              class="btn-outline"
              @click="onRemoverAvatar(user)"
            >
              Remover foto
            </button>

            <button
              v-if="!ehPropriaConta(user.id)"
              type="button"
              class="btn-outline"
              :class="{ 'btn-warn': user.enabled }"
              @click="onAlternarStatus(user)"
            >
              {{ user.enabled ? 'Desativar' : 'Reativar' }}
            </button>

            <button
              v-if="!ehPropriaConta(user.id)"
              type="button"
              class="btn-danger"
              @click="onExcluirUsuario(user)"
            >
              Excluir conta
            </button>
          </div>
        </div>
      </div>

      <div v-if="adminStore.totalPaginasUsuarios > 1" class="pagination">
        <button
          class="btn-outline"
          :disabled="adminStore.paginaUsuarios <= 0"
          @click="buscarUsuarios(adminStore.paginaUsuarios - 1)"
        >
          Anterior
        </button>
        <span class="sub">
          Página {{ adminStore.paginaUsuarios + 1 }} de {{ adminStore.totalPaginasUsuarios }}
        </span>
        <button
          class="btn-outline"
          :disabled="adminStore.paginaUsuarios + 1 >= adminStore.totalPaginasUsuarios"
          @click="buscarUsuarios(adminStore.paginaUsuarios + 1)"
        >
          Próxima
        </button>
      </div>
    </section>

    <section v-else-if="activeTab === 'reviews'" class="tab-content">
      <p v-if="carregando" class="empty-state">Carregando resenhas...</p>
      <p v-else-if="adminStore.resenhas.length === 0" class="empty-state">
        Nenhuma resenha cadastrada.
      </p>

      <div v-else class="items-list">
        <div v-for="review in adminStore.resenhas" :key="review.id" class="review-card">
          <div class="review-top">
            <div class="user-main">
              <img :src="review.userAvatarUrl || defaultAvatar" alt="Avatar" class="avatar-sm" />
              <div class="user-meta">
                <strong>{{ review.userDisplayName }}</strong>
                <span class="sub">
                  @{{ review.username }} em <em>{{ review.bookTitle }}</em>
                </span>
              </div>
            </div>
            <span class="sub">{{ formatarData(review.createdAt) }}</span>
          </div>

          <div class="rating-row">
            <span v-for="n in 5" :key="n" class="star" :class="{ filled: n <= Math.round(review.rating / 2) }">
              ★
            </span>
            <span v-if="review.containsSpoilers" class="badge badge-warn">Spoiler</span>
          </div>

          <p v-if="review.text" class="review-text">{{ review.text }}</p>
          <p v-else class="sub">(Avaliação sem texto)</p>

          <div class="actions">
            <router-link :to="`/livro/${review.bookId}`" class="btn-outline link-btn">
              Ver livro
            </router-link>
            <button type="button" class="btn-danger" @click="onApagarResenha(review)">
              Apagar resenha
            </button>
          </div>
        </div>
      </div>

      <div v-if="adminStore.totalPaginasResenhas > 1" class="pagination">
        <button
          class="btn-outline"
          :disabled="adminStore.paginaResenhas <= 0"
          @click="buscarResenhas(adminStore.paginaResenhas - 1)"
        >
          Anterior
        </button>
        <span class="sub">
          Página {{ adminStore.paginaResenhas + 1 }} de {{ adminStore.totalPaginasResenhas }}
        </span>
        <button
          class="btn-outline"
          :disabled="adminStore.paginaResenhas + 1 >= adminStore.totalPaginasResenhas"
          @click="buscarResenhas(adminStore.paginaResenhas + 1)"
        >
          Próxima
        </button>
      </div>
    </section>

    <section v-else-if="activeTab === 'new-admin'" class="tab-content">
      <form class="admin-form" @submit.prevent="onCriarAdmin">
        <h3>Cadastrar novo administrador</h3>

        <label>
          Username
          <input
            v-model="novoAdmin.username"
            type="text"
            minlength="3"
            maxlength="30"
            placeholder="ex: moderador_estante"
            required
          />
        </label>

        <label>
          Nome de exibição
          <input
            v-model="novoAdmin.displayName"
            type="text"
            placeholder="ex: Ana Moderadora"
          />
        </label>

        <label>
          E-mail
          <input
            v-model="novoAdmin.email"
            type="email"
            placeholder="admin2@estante.local"
            required
          />
        </label>

        <label>
          Senha (mínimo 8 caracteres)
          <input
            v-model="novoAdmin.password"
            type="password"
            minlength="8"
            maxlength="72"
            required
          />
        </label>

        <button type="submit" class="btn-primary" :disabled="enviando">
          {{ enviando ? 'Cadastrando...' : 'Criar conta Admin' }}
        </button>
      </form>
    </section>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import defaultAvatar from '../assets/user_black.png'
import { useAdminStore } from '../stores/adminStore'
import { useAutenticacaoStore } from '../stores/autenticacaoStore'

const adminStore = useAdminStore()
const autenticacaoStore = useAutenticacaoStore()

const activeTab = ref('users')
const busca = ref('')
const carregando = ref(false)
const enviando = ref(false)
const feedback = ref({ type: '', text: '' })

const novoAdmin = ref({
  username: '',
  displayName: '',
  email: '',
  password: ''
})

const mostrarFeedback = (type, text) => {
  feedback.value = { type, text }
}

const extrairErro = (e, fallback) => {
  return e.response?.data?.message || fallback
}

const ehPropriaConta = (id) => {
  return autenticacaoStore.usuario?.id === id
}

const formatarData = (iso) => {
  return new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
}

const buscarUsuarios = async (page = 0) => {
  carregando.value = true
  try {
    await adminStore.carregarUsuarios({ q: busca.value, page })
  } catch (e) {
    mostrarFeedback('error', extrairErro(e, 'Não foi possível carregar os usuários.'))
  } finally {
    carregando.value = false
  }
}

const buscarResenhas = async (page = 0) => {
  carregando.value = true
  try {
    await adminStore.carregarResenhas({ page })
  } catch (e) {
    mostrarFeedback('error', extrairErro(e, 'Não foi possível carregar as resenhas.'))
  } finally {
    carregando.value = false
  }
}

const onRemoverAvatar = async (user) => {
  if (!window.confirm(`Remover a foto de perfil de @${user.username}?`)) return
  try {
    await adminStore.removerAvatar(user.id)
    mostrarFeedback('success', `Foto de perfil de @${user.username} removida.`)
  } catch (e) {
    mostrarFeedback('error', extrairErro(e, 'Não foi possível remover a foto.'))
  }
}

const onAlternarStatus = async (user) => {
  const ativar = !user.enabled
  const acao = ativar ? 'reativar' : 'desativar'
  if (!window.confirm(`Deseja ${acao} a conta @${user.username}?`)) return
  try {
    await adminStore.atualizarStatus(user.id, ativar)
    mostrarFeedback('success', `Conta @${user.username} ${ativar ? 'reativada' : 'desativada'}.`)
  } catch (e) {
    mostrarFeedback('error', extrairErro(e, `Não foi possível ${acao} a conta.`))
  }
}

const onExcluirUsuario = async (user) => {
  const ok = window.confirm(
    `ATENÇÃO: excluir definitivamente @${user.username}? Todos os dados (resenhas, comentários, curtidas, listas, estante e seguidores) serão apagados.`
  )
  if (!ok) return
  try {
    await adminStore.excluirUsuario(user.id)
    mostrarFeedback('success', `Conta @${user.username} excluída definitivamente.`)
  } catch (e) {
    mostrarFeedback('error', extrairErro(e, 'Não foi possível excluir a conta.'))
  }
}

const onApagarResenha = async (review) => {
  if (!window.confirm(`Apagar a resenha de @${review.username} em "${review.bookTitle}"?`)) return
  try {
    await adminStore.apagarResenha(review.id)
    mostrarFeedback('success', 'Resenha apagada com sucesso.')
  } catch (e) {
    mostrarFeedback('error', extrairErro(e, 'Não foi possível apagar a resenha.'))
  }
}

const onCriarAdmin = async () => {
  enviando.value = true
  feedback.value = { type: '', text: '' }
  try {
    const criado = await adminStore.criarAdmin(novoAdmin.value)
    novoAdmin.value = { username: '', displayName: '', email: '', password: '' }
    mostrarFeedback('success', `Administrador @${criado.username} criado com sucesso.`)
    await buscarUsuarios(0)
  } catch (e) {
    mostrarFeedback('error', extrairErro(e, 'Não foi possível criar o administrador.'))
  } finally {
    enviando.value = false
  }
}

onMounted(() => buscarUsuarios(0))

watch(activeTab, (aba) => {
  feedback.value = { type: '', text: '' }
  if (aba === 'users') buscarUsuarios(adminStore.paginaUsuarios)
  if (aba === 'reviews') buscarResenhas(adminStore.paginaResenhas)
})
</script>

<style scoped>
.admin-page {
  max-width: 960px;
  margin: 0 auto;
  padding: 2rem 1rem;
  color: var(--text-primary);
}
.admin-header h1 {
  margin: 0 0 0.35rem;
}
.admin-header p {
  margin: 0 0 1.5rem;
  color: var(--text-secondary);
}
.admin-tabs {
  display: flex;
  gap: 1.5rem;
  border-bottom: 1px solid var(--border-color);
  margin-bottom: 1.5rem;
}
.admin-tabs button {
  background: none;
  border: none;
  color: var(--text-secondary);
  font-size: 1.05rem;
  font-weight: bold;
  padding: 0.5rem 0;
  cursor: pointer;
  position: relative;
}
.admin-tabs button:hover {
  color: var(--text-primary);
}
.admin-tabs button.active {
  color: var(--brand-primary);
}
.admin-tabs button.active::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 2px;
  background-color: var(--brand-primary);
}
.feedback {
  padding: 0.75rem 1rem;
  border-radius: 6px;
  margin-bottom: 1.25rem;
  font-size: 0.95rem;
}
.feedback.success {
  border: 1px solid var(--brand-primary);
  color: var(--brand-primary);
  background-color: var(--bg-secondary);
}
.feedback.error {
  border: 1px solid #d9534f;
  color: #d9534f;
  background-color: var(--bg-secondary);
}
.search-bar {
  display: flex;
  gap: 0.75rem;
  margin-bottom: 1.5rem;
}
.search-bar input {
  flex: 1;
  padding: 0.75rem;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background-color: var(--bg-primary);
  color: var(--text-primary);
}
.items-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}
.card-row,
.review-card,
.admin-form {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 1.25rem;
}
.card-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
}
.review-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
  margin-bottom: 0.75rem;
}
.user-main {
  display: flex;
  align-items: center;
  gap: 0.85rem;
}
.user-meta {
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
}
.user-title {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid var(--border-color);
  background-color: #e9ecef;
}
.avatar-sm {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid var(--border-color);
  background-color: #e9ecef;
}
.sub {
  font-size: 0.85rem;
  color: var(--text-secondary);
}
.badge {
  font-size: 0.7rem;
  font-weight: 700;
  padding: 0.15rem 0.45rem;
  border-radius: 4px;
  text-transform: uppercase;
}
.badge-admin {
  background-color: var(--brand-primary);
  color: #111;
}
.badge-user {
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
}
.badge-active {
  border: 1px solid var(--brand-primary);
  color: var(--brand-primary);
}
.badge-disabled,
.badge-warn {
  border: 1px solid #d9534f;
  color: #d9534f;
}
.rating-row {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 0.5rem;
}
.star {
  color: var(--border-color);
  font-size: 1.1rem;
}
.star.filled {
  color: #ffd700;
}
.review-text {
  margin: 0.25rem 0 1rem;
  color: var(--text-secondary);
  line-height: 1.5;
  white-space: pre-wrap;
}
.actions {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.btn-primary {
  padding: 0.65rem 1.25rem;
  background-color: var(--brand-primary);
  color: #111;
  font-weight: bold;
  border: none;
  border-radius: 6px;
  cursor: pointer;
}
.btn-primary:hover:not(:disabled) {
  background-color: var(--brand-hover);
}
.btn-primary:disabled {
  background-color: var(--bg-tertiary);
  color: var(--text-secondary);
  cursor: not-allowed;
}
.btn-outline {
  padding: 0.4rem 0.85rem;
  border: 1px solid var(--border-color);
  background-color: transparent;
  color: var(--text-primary);
  border-radius: 6px;
  font-size: 0.85rem;
  cursor: pointer;
}
.btn-outline:hover:not(:disabled) {
  background-color: var(--bg-tertiary);
}
.btn-outline:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.btn-warn {
  border-color: #e0a800;
  color: #e0a800;
}
.btn-warn:hover {
  background-color: #e0a800;
  color: #111;
}
.btn-danger {
  padding: 0.4rem 0.85rem;
  border: 1px solid #d9534f;
  background-color: transparent;
  color: #d9534f;
  border-radius: 6px;
  font-size: 0.85rem;
  cursor: pointer;
}
.btn-danger:hover {
  background-color: #d9534f;
  color: #fff;
}
.link-btn {
  text-decoration: none;
  display: inline-flex;
  align-items: center;
}
.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 1rem;
  margin-top: 1.5rem;
}
.empty-state {
  color: var(--text-muted);
  font-style: italic;
}
.admin-form {
  max-width: 460px;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}
.admin-form h3 {
  margin: 0;
}
.admin-form label {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  font-size: 0.9rem;
  color: var(--text-secondary);
}
.admin-form input {
  padding: 0.65rem;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background-color: var(--bg-primary);
  color: var(--text-primary);
}
</style>