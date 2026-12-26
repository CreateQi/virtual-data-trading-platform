export async function encryptPassword(bytes, publicKey, challenge) {
  if (window.crypto?.subtle) {
    const key = await crypto.subtle.importKey('spki', Uint8Array.from(atob(publicKey), c => c.charCodeAt(0)),
      { name: 'RSA-OAEP', hash: 'SHA-256' }, false, ['encrypt'])
    const ciphertext = await crypto.subtle.encrypt({ name: 'RSA-OAEP', label: new TextEncoder().encode(challenge) }, key, bytes)
    return btoa(String.fromCharCode(...new Uint8Array(ciphertext)))
  } else {
    const { default: forge } = await import('node-forge')
    const key = forge.pki.publicKeyFromAsn1(forge.asn1.fromDer(atob(publicKey)))
    const ciphertext = key.encrypt(String.fromCharCode(...bytes), 'RSA-OAEP', {
      md: forge.md.sha256.create(),
      label: forge.util.encodeUtf8(challenge),
      seed: String.fromCharCode(...window.crypto.getRandomValues(new Uint8Array(32)))
    })
    return btoa(ciphertext)
  }
}
