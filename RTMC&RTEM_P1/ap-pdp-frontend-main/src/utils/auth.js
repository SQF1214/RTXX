import Cookies from 'js-cookie'

const TokenKey = 'goodyear_iot_token'
const TokenHead = 'goodyear_iot_token_head'
const RefreshToken = 'goodyear_iot_refresh_token'

export function getToken() {
  return Cookies.get(TokenKey)
}

export function setToken(token, days = 7) {
  return Cookies.set(TokenKey, token, { expires: days })
}

export function removeToken() {
  return Cookies.remove(TokenKey)
}

export function getTokenHead() {
  return Cookies.get(TokenHead)
}

export function setTokenHead(head, days = 7) {
  return Cookies.set(TokenHead, head, { expires: days })
}

export function removeTokenHead() {
  return Cookies.remove(TokenHead)
}

export function setRefreshToken(token, days = 7) {
  return Cookies.set(RefreshToken, token, { expires: days })
}
export function getRefreshToken() {
  return Cookies.get(RefreshToken)
}
export function removeRefreshToken() {
  return Cookies.remove(RefreshToken)
}