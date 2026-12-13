import { useSyncExternalStore } from 'react'
import { useAuth } from './context/useAuth'

export type CartItem = {
  code: string
  name: string
  image: string
  price: number
  size?: string
  power?: number
  color?: string
  quantity: number
}

function subscribe(refresh: () => void) {
  window.addEventListener('storage', refresh)
  window.addEventListener('cart-change', refresh)
  return () => {
    window.removeEventListener('storage', refresh)
    window.removeEventListener('cart-change', refresh)
  }
}

export function useCart() {
  const { user } = useAuth()
  const key = 'smartFurniture.cart.' + (user?.userId ?? 'guest')
  const read = () => localStorage.getItem(key) ?? '[]'
  const items: CartItem[] = JSON.parse(useSyncExternalStore(subscribe, read))

  function save(next: CartItem[]) {
    localStorage.setItem(key, JSON.stringify(next))
    window.dispatchEvent(new Event('cart-change'))
  }

  function put(item: CartItem, stock: number, original?: CartItem) {
    const current: CartItem[] = JSON.parse(read())
    let index = current.length
    if (original) {
      index = current.findIndex(i => sameVariant(i, original))
      if (index < 0 || current[index].quantity !== original.quantity) return false
      current.splice(index, 1)
    }
    const remaining = stock - countProduct(current, item.code)
    if (item.quantity < 1 || item.quantity > remaining) return false
    const match = current.find(i => sameVariant(i, item))
    if (match) Object.assign(match, item, { quantity: match.quantity + item.quantity })
    else current.splice(index, 0, item)
    save(current)
    return true
  }

  return {
    items,
    add: (item: CartItem, stock: number) => put(item, stock),
    update: (original: CartItem, item: CartItem, stock: number) => put(item, stock, original),
    remove: (index: number) => save(items.filter((_, i) => i !== index))
  }
}

export function countProduct(items: CartItem[], code: string) {
  return items.reduce((sum, item) => sum + (item.code === code ? item.quantity : 0), 0)
}

function sameVariant(a: CartItem, b: CartItem) {
  return a.code === b.code && a.size === b.size && a.color === b.color && a.power === b.power
}
