const TOKEN_KEY = 'inspection_token'
const USER_KEY = 'inspection_user'

const getStoredValue = key => sessionStorage.getItem(key)
const clearStoredValue = key => {
  localStorage.removeItem(key)
  sessionStorage.removeItem(key)
}

const saveStoredValue = (key, value) => {
  clearStoredValue(key)
  sessionStorage.setItem(key, value)
}

export const apiFetch = async (input, init = {}) => {
  const headers = new Headers(init.headers || {})
  const token = getStoredValue(TOKEN_KEY)
  if (token) headers.set('Authorization', `Bearer ${token}`)

  const response = await window.fetch(input, { ...init, headers })
  if (response.status === 401 && !String(input).endsWith('/api/login')) {
    clearStoredValue(TOKEN_KEY)
    clearStoredValue(USER_KEY)
    window.dispatchEvent(new Event('inspection-auth-expired'))
  }
  return response
}

export const saveAuthToken = token => saveStoredValue(TOKEN_KEY, token)
export const clearAuthToken = () => clearStoredValue(TOKEN_KEY)
export const hasAuthToken = () => Boolean(getStoredValue(TOKEN_KEY))
export const saveAuthUser = user => saveStoredValue(USER_KEY, JSON.stringify(user))
export const getAuthUser = () => getStoredValue(USER_KEY)
export const clearAuthUser = () => clearStoredValue(USER_KEY)
