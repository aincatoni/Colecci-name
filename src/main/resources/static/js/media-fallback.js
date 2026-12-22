(() => {
  function activarFallback(img) {
    if (!img || !img.matches('img[data-fallback-media]')) {
      return;
    }
    img.hidden = true;
    const contenedor = img.parentElement;
    if (!contenedor) {
      return;
    }
    const placeholder = contenedor.querySelector('[data-media-placeholder]');
    if (placeholder) {
      placeholder.hidden = false;
    }
  }

  document.addEventListener('error', (event) => {
    if (event.target instanceof HTMLImageElement) {
      activarFallback(event.target);
    }
  }, true);

  function revisarImagenesRotas() {
    document.querySelectorAll('img[data-fallback-media]').forEach((img) => {
      if (img.complete && img.naturalWidth === 0) {
        activarFallback(img);
      }
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', revisarImagenesRotas);
  } else {
    revisarImagenesRotas();
  }
})();
