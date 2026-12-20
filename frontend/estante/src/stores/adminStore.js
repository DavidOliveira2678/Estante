import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '../services/api'

export const useAdminStore = defineStore('adminStore', () => {
  const usuarios = ref([])
  const paginaUsuarios = ref(0)
  const totalPaginasUsuarios = ref(0)

  const resenhas = ref([])
  const paginaResenhas = ref(0)
  const totalPaginasResenhas = ref(0)

  const carregarUsuarios = async ({ q = '', page = 0, size = 20 } = {}) => {
    const params = { page, size, sort: 'createdAt,desc' }
    if (q.trim()) params.q = q.trim()
    const { data } = await api.get('/api/admin/users', { params })
    usuarios.value = data.content
    paginaUsuarios.value = data.number
    totalPaginasUsuarios.value = data.totalPages
  }

  const criarAdmin = async ({ username, email, password, displayName }) => {
    const { data } = await api.post('/api/admin/admins', {
      username: username.trim(),
      email: email.trim(),
      password,
      displayName: displayName.trim()
    })
    return data
  }

  const atualizarStatus = async (userId, enabled) => {
    const { data } = await api.patch(`/api/admin/users/${userId}/status`, { enabled })
    usuarios.value = usuarios.value.map(u => (u.id === userId ? data : u))
    return data
  }

  const removerAvatar = async (userId) => {
    const { data } = await api.delete(`/api/admin/users/${userId}/avatar`)
    usuarios.value = usuarios.value.map(u => (u.id === userId ? data : u))
    return data
  }

  const excluirUsuario = async (userId) => {
    await api.delete(`/api/admin/users/${userId}`)
    usuarios.value = usuarios.value.filter(u => u.id !== userId)
    resenhas.value = resenhas.value.filter(r => r.userId !== userId)
  }

  const carregarResenhas = async ({ page = 0, size = 20 } = {}) => {
    const { data } = await api.get('/api/admin/reviews', {
      params: { page, size, sort: 'createdAt,desc' }
    })
    resenhas.value = data.content
    paginaResenhas.value = data.number
    totalPaginasResenhas.value = data.totalPages
  }

  const apagarResenha = async (reviewId) => {
    await api.delete(`/api/reviews/${reviewId}`)
    resenhas.value = resenhas.value.filter(r => r.id !== reviewId)
  }

  return {
    usuarios,
    paginaUsuarios,
    totalPaginasUsuarios,
    resenhas,
    paginaResenhas,
    totalPaginasResenhas,
    carregarUsuarios,
    criarAdmin,
    atualizarStatus,
    removerAvatar,
    excluirUsuario,
    carregarResenhas,
    apagarResenha
  }
})