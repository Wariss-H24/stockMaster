/** Formate une valeur pour un CSV lu par Excel en français (séparateur « ; »). */
function cellule(valeur) {
  let texte = valeur == null ? '' : String(valeur)
  // Un texte commençant ainsi serait exécuté comme une formule par le tableur
  if (typeof valeur === 'string' && /^[=+\-@\t\r]/.test(texte)) texte = "'" + texte
  return /[";\n\r]/.test(texte) ? `"${texte.replace(/"/g, '""')}"` : texte
}

/** colonnes : [{ titre, valeur: ligne => ... }] */
export function exporterCsv(nom, colonnes, lignes) {
  const contenu = [
    colonnes.map(c => cellule(c.titre)).join(';'),
    ...lignes.map(l => colonnes.map(c => cellule(c.valeur(l))).join(';'))
  ].join('\r\n')
  // Le BOM permet à Excel de reconnaître l'UTF-8 (accents)
  const url = URL.createObjectURL(new Blob(['\ufeff' + contenu], { type: 'text/csv;charset=utf-8' }))
  const lien = document.createElement('a')
  lien.href = url
  lien.download = `${nom}-${new Date().toISOString().slice(0, 10)}.csv`
  lien.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
