import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../services/api'

const TOKEN_KEY = 'estante_token'

export const useAutenticacaoStore = defineStore('autenticacaoStore', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY))
  const usuario = ref(null)
  const isAuthenticated = computed(() => !!token.value)
  const isAdmin = computed(() => usuario.value?.role === 'ADMIN')

  const mapUsuario = (u) => ({
    id: u.id,
    username: u.username,
    nome: u.displayName,
    avatar: u.avatarUrl,
    bio: u.bio,
    role: u.role,
    enabled: u.enabled
  })

  const logout = () => {
    token.value = null
    usuario.value = null
    localStorage.removeItem(TOKEN_KEY)
  }

  const carregarUsuario = async () => {
    if (!token.value) return
    try {
      const { data } = await api.get('/api/me')
      usuario.value = mapUsuario(data)
    } catch (error) {
      logout()
    }
  }

  const login = async ({ email, password }) => {
    const { data } = await api.post('/api/auth/login', { login: email, password })
    token.value = data.token
    localStorage.setItem(TOKEN_KEY, data.token)
    await carregarUsuario()
  }

  const registrar = async ({ name, username, email, password }) => {
    await api.post('/api/auth/register', {
      username, email, password, displayName: name
    })
  }

  const atualizarPerfil = async ({ nome, bio }) => {
    const { data } = await api.put('/api/me', {
      displayName: nome, bio
    })
    usuario.value = mapUsuario(data)
  }

  const uploadAvatar = async (file) => {
    const formData = new FormData()
    formData.append('file', file)
    const { data } = await api.post('/api/me/avatar', formData)
    usuario.value = mapUsuario(data)
    return data
  }

  const removerAvatar = async () => {
    const { data } = await api.delete('/api/me/avatar')
    usuario.value = mapUsuario(data)
    return data
  }

  return { token, usuario, isAuthenticated, isAdmin, login, registrar, 
    carregarUsuario, atualizarPerfil, uploadAvatar, removerAvatar, logout }
})