/**
 * Ouvre une fenêtre d'impression pour un QR code.
 * Les textes passent par textContent : un nom de produit ne peut pas injecter de HTML.
 */
export function imprimerQr({ url, titre, detail }) {
  const win = window.open('', '_blank')
  if (!win) return false // fenêtre bloquée par le navigateur
  const doc = win.document
  doc.title = `QR — ${titre}`
  doc.body.style.cssText = 'font-family:sans-serif;text-align:center;padding:40px'

  const image = doc.createElement('img')
  image.style.cssText = 'width:300px;height:300px;border:1px solid #e2e8f0;border-radius:8px'
  const h2 = doc.createElement('h2')
  h2.style.fontSize = '16px'
  h2.textContent = titre
  const p = doc.createElement('p')
  p.style.cssText = 'font-size:12px;color:#666'
  p.textContent = detail

  doc.body.append(image, h2, p)
  image.onload = () => { win.print(); win.close() }
  image.src = url
  return true
}
