import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '../services/api'
import { useAutenticacaoStore } from './autenticacaoStore'

export const useSocialStore = defineStore('socialStore', () => {
  const friends = ref([])
  const resultadosBusca = ref([])
  const feed = ref([])

  const mapUsuario = (u) => ({
    id: u.id,
    name: u.displayName || u.username,
    username: u.username,
    avatar: u.avatarUrl || ''
  })

  const carregarAmigos = async () => {
    const auth = useAutenticacaoStore()
    if (!auth.usuario) return
    try {
      const { data } = await api.get(`/api/users/${auth.usuario.id}/following`, {
        params: { size: 100 }
      })
      friends.value = await Promise.all(
        data.content.map(async (f) => {
          const { data: u } = await api.get(`/api/users/${f.followingId}`)
          return mapUsuario(u)
        })
      )
    } catch (error) {
      console.error('Erro ao carregar amigos:', error)
    }
  }

  const buscarUsuarios = async (q) => {
    const termo = q.trim()
    if (termo.length < 2) {
      resultadosBusca.value = []
      return
    }
    const auth = useAutenticacaoStore()
    const { data } = await api.get('/api/users', { params: { q: termo, size: 12 } })
    resultadosBusca.value = data.content
      .filter(u => u.id !== auth.usuario?.id)
      .map(mapUsuario)
  }

  const estaSeguindo = (id) => friends.value.some(f => f.id === id)
  const seguir = async (user) => {
    await api.post(`/api/users/${user.id}/follow`)
    if (!estaSeguindo(user.id)) friends.value.push(user)
  }

  const deixarDeSeguir = async (id) => {
    await api.delete(`/api/users/${id}/follow`)
    friends.value = friends.value.filter(f => f.id !== id)
  }

  const mapAtividade = (a) => ({
    id: a.id,
    type: a.type,
    actorId: a.actor.id,
    actorUsername: a.actor.username,
    bookId: a.book.id,
    reviewId: a.reviewId ?? null,
    containsSpoilers: Boolean(a.containsSpoilers),
    userName: a.actor.displayName || a.actor.username,
    userAvatar: a.actor.avatarUrl || '',
    action: a.type === 'BOOK_FINISHED' ? 'terminou de ler' : 'escreveu uma resenha para',
    bookTitle: a.book.title,
    bookCover: a.book.coverUrl,
    rating: a.rating ? Math.round(a.rating / 2) : 0,
    review: a.text || null,
    date: new Date(a.createdAt).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' }),
    editado: Boolean(a.updatedAt)
  })

  const denunciarUsuario = async (reportedUserId, reason) => {
    await api.post('/api/reports', {
      reportedUserId,
      reason: reason.trim()
    })
  }

  const carregarFeed = async () => {
    try {
      const { data } = await api.get('/api/feed', { params: { size: 20 } })
      feed.value = data.content.filter(a => a.book).map(mapAtividade)
    } catch (error) {
      console.error('Erro ao carregar o feed:', error)
    }
  }

  const editarResenha = async (reviewId, { rating, text, containsSpoilers = false }) => {
    const { data } = await api.put(`/api/reviews/${reviewId}`, {
      rating: rating * 2,
      text: (text ?? '').trim(),
      containsSpoilers
    })
    feed.value = feed.value.map(item => {
      if (item.reviewId !== reviewId) return item
      const editado = Boolean(
        data.createdAt &&
        data.updatedAt &&
        new Date(data.updatedAt).getTime() - new Date(data.createdAt).getTime() > 1000
      )
      return {
        ...item,
        rating: Math.round(data.rating / 2),
        review: data.text || null,
        containsSpoilers: Boolean(data.containsSpoilers),
        editado
      }
    })
  }

  const apagarResenha = async (reviewId) => {
    await api.delete(`/api/reviews/${reviewId}`)
    feed.value = feed.value.filter(item => item.reviewId !== reviewId)
  }

  return {
    friends,
    resultadosBusca,
    feed,
    carregarAmigos,
    buscarUsuarios,
    estaSeguindo,
    seguir,
    deixarDeSeguir,
    carregarFeed,
    editarResenha,
    apagarResenha,
    denunciarUsuario
  }
})