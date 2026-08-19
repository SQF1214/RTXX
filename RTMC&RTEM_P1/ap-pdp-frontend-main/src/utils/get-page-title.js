import defaultSettings from '@/settings'

const title = defaultSettings.title || '普兰店数智工厂'

export default function getPageTitle(pageTitle) {
  if (pageTitle) {
    return `${pageTitle} - ${title}`
  }
  return `${title}`
}
