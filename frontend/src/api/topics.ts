import { api } from './client'
import type { Topic } from './types'

export const listTopics = () => api<Topic[]>('/topics')

export const updateTopicSelection = (topicIds: number[]) =>
  api<Topic[]>('/topics/selection', {
    method: 'PUT',
    body: JSON.stringify({ topicIds }),
  })
