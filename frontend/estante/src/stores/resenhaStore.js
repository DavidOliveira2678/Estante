import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../services/api'

export const useReviewStore = defineStore('reviewStore', () => {
  const resenhasPorLivro = ref({})
  const comentariosPorResenha = ref({})
  const usuarios = ref({})

  const buscarUsuario = async (id) => {
    if (usuarios.value[id]) return usuarios.value[id]
    try {
      const { data } = await api.get(`/api/users/${id}`)
      usuarios.value[id] = {
        nome: data.displayName || data.username,
        avatar: data.avatarUrl || ''
      }
    } catch (error) {
      usuarios.value[id] = { nome: 'Usuário', avatar: '' }
    }
    return usuarios.value[id]
  }

  const foiEditado = (createdAt, updatedAt) => {
    if (!createdAt || !updatedAt) return false
    return new Date(updatedAt).getTime() - new Date(createdAt).getTime() > 1000
  }

  const mapResenha = (r) => ({
    id: r.id,
    userId: r.userId,
    livroId: r.bookId,
    rating: Math.round(r.rating / 2),
    text: r.text,
    containsSpoilers: Boolean(r.containsSpoilers),
    date: new Date(r.createdAt).toLocaleDateString('pt-BR'),
    editado: foiEditado(r.createdAt, r.updatedAt),
    user: usuarios.value[r.userId]?.nome ?? 'Usuário',
    avatar: usuarios.value[r.userId]?.avatar ?? ''
  })

  const mapComentario = (c) => ({
    id: c.id,
    reviewId: c.reviewId,
    userId: c.userId,
    text: c.text,
    date: new Date(c.createdAt).toLocaleDateString('pt-BR'),
    editado: Boolean(c.updatedAt),
    user: usuarios.value[c.userId]?.nome ?? 'Usuário',
    avatar: usuarios.value[c.userId]?.avatar ?? ''
  })

  const carregarResenhas = async (livroId) => {
    try {
      const { data } = await api.get(`/api/books/${livroId}/reviews`, {
        params: { size: 20, sort: 'createdAt,desc' }
      })
      const ids = [...new Set(data.content.map(r => r.userId))]
      await Promise.all(ids.map(buscarUsuario))
      resenhasPorLivro.value[livroId] = data.content.map(mapResenha)
    } catch (error) {
      console.error('Erro ao carregar resenhas:', error)
    }
  }

  const publicarResenha = async (livroId, { rating, text }) => {
    const { data } = await api.post('/api/reviews', {
      bookId: livroId,
      rating: rating * 2,
      text,
      containsSpoilers: false
    })
    await buscarUsuario(data.userId)
    const lista = resenhasPorLivro.value[livroId] ?? []
    resenhasPorLivro.value[livroId] = [mapResenha(data), ...lista]
  }

  const editarResenha = async (livroId, reviewId, { rating, text, containsSpoilers = false }) => {
    const { data } = await api.put(`/api/reviews/${reviewId}`, {
      rating: rating * 2,
      text: text.trim(),
      containsSpoilers
    })
    await buscarUsuario(data.userId)
    const lista = resenhasPorLivro.value[livroId] ?? []
    resenhasPorLivro.value[livroId] = lista.map(r =>
      r.id === reviewId ? mapResenha(data) : r
    )
  }

  const apagarResenha = async (livroId, reviewId) => {
    await api.delete(`/api/reviews/${reviewId}`)
    const lista = resenhasPorLivro.value[livroId] ?? []
    resenhasPorLivro.value[livroId] = lista.filter(r => r.id !== reviewId)
    delete comentariosPorResenha.value[reviewId]
  }

  const carregarComentarios = async (reviewId) => {
    const { data } = await api.get(`/api/reviews/${reviewId}/comments`, {
      params: { size: 50, sort: 'createdAt,asc' }
    })
    const ids = [...new Set(data.content.map(c => c.userId))]
    await Promise.all(ids.map(buscarUsuario))
    comentariosPorResenha.value[reviewId] = data.content.map(mapComentario)
  }

  const adicionarComentario = async (reviewId, text) => {
    const { data } = await api.post(`/api/reviews/${reviewId}/comments`, {
      text: text.trim()
    })
    await buscarUsuario(data.userId)
    const lista = comentariosPorResenha.value[reviewId] ?? []
    comentariosPorResenha.value[reviewId] = [...lista, mapComentario(data)]
  }

  const editarComentario = async (reviewId, commentId, text) => {
    const { data } = await api.put(`/api/comments/${commentId}`, {
      text: text.trim()
    })
    await buscarUsuario(data.userId)
    const lista = comentariosPorResenha.value[reviewId] ?? []
    comentariosPorResenha.value[reviewId] = lista.map(c =>
      c.id === commentId ? mapComentario(data) : c
    )
  }

  const apagarComentario = async (reviewId, commentId) => {
    await api.delete(`/api/comments/${commentId}`)
    const lista = comentariosPorResenha.value[reviewId] ?? []
    comentariosPorResenha.value[reviewId] = lista.filter(c => c.id !== commentId)
  }

  const getReviewsByLivroId = (livroId) => {
    return computed(() => resenhasPorLivro.value[livroId] ?? [])
  }

  return {
    resenhasPorLivro,
    comentariosPorResenha,
    carregarResenhas,
    publicarResenha,
    editarResenha,
    apagarResenha,
    carregarComentarios,
    adicionarComentario,
    editarComentario,
    apagarComentario,
    getReviewsByLivroId
  }
})