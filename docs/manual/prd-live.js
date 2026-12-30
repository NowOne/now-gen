// 로컬 파일로 연 매뉴얼에서도 동작하도록 같은 폴더의 변경 번호만 주기적으로 읽는다.
(() => {
  let version = document.currentScript.dataset.version;
  const panel = document.getElementById('prd-summary');
  let busy = false;

  function read(file) {
    return new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = file + '?' + Date.now();
      script.onload = () => {
        script.remove();
        resolve(script.dataset.revision);
      };
      script.onerror = () => {
        script.remove();
        reject(new Error(file));
      };
      document.head.append(script);
    });
  }

  async function sync() {
    if (busy || document.hidden) return;
    busy = true;
    try {
      const next = await read('prd-version.js');
      if (!next || version === next) return;
      await read('prd-data.js');
      const update = window.nowPrdUpdate;
      delete window.nowPrdUpdate;
      if (update?.version !== next) return;
      if (panel) panel.innerHTML = update.guide;
      else updateDashboard(update.prd);
      version = next;
    } catch (error) {
      console.warn('PRD 갱신 대기', error);
    } finally {
      busy = false;
    }
  }

  document.addEventListener('visibilitychange', sync);
  window.addEventListener('pageshow', sync);
  setInterval(sync, 1000);
})();
