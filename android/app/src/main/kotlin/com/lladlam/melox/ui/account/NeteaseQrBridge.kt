package com.lladlam.melox.ui.account

/**
 * The NetEase login endpoint creates its QR key and polls it from the page
 * context. Keeping that exchange in a same-origin WebView preserves the exact
 * browser cookies and request context used by the original login flow.
 */
internal object NeteaseQrBridge {
    const val PAGE_URL = "https://music.163.com/#/login"
    const val QR_CONTENT_PREFIX = "http://music.163.com/login?codekey="
    const val REPORT_PREFIX = "MELOXQR:"

    const val BOOTSTRAP_JS = """
(function(){
  if (window.__meloxQrBoot) return 1;
  window.__meloxQrBoot = true;
  var state = window.__meloxQrState = {unikey:'',code:0,stage:'boot',error:''};
  function publish(){
    try {
      document.title = 'MELOXQR:' + JSON.stringify({
        unikey: state.unikey,
        code: state.code,
        stage: state.stage,
        error: state.error,
        ts: Date.now()
      });
    } catch (_) {}
  }
  function post(url, body){
    return fetch(url, {
      method: 'POST',
      credentials: 'include',
      headers: {'Content-Type':'application/x-www-form-urlencoded'},
      body: body
    }).then(function(response){ return response.text(); });
  }
  function value(text, key){
    var match = String(text || '').match(new RegExp('"' + key + '"\\s*:\\s*"?([^",}]+)'));
    return match ? match[1] : '';
  }
  function poll(){
    if (!state.unikey) return;
    var key = encodeURIComponent(state.unikey);
    post('/api/login/qrcode/client/login?key=' + key + '&type=1', 'key=' + key + '&type=1')
      .then(function(text){
        state.code = parseInt(value(text, 'code') || '0', 10) || 0;
        state.stage = 'poll-' + state.code;
        if (state.code === 800 || state.code === 803 || state.code >= 8000) {
          if (state.code >= 8000) state.error = String(text || '').slice(0, 160);
          publish();
          return;
        }
        publish();
        setTimeout(poll, 2200 + Math.floor(Math.random() * 900));
      })
      .catch(function(error){
        state.stage = 'poll-error';
        state.error = String(error || '');
        publish();
        setTimeout(poll, 2500);
      });
  }
  state.stage = 'unikey';
  publish();
  post('/api/login/qrcode/unikey?type=1', 'type=1')
    .then(function(text){
      state.unikey = value(text, 'unikey');
      state.stage = state.unikey ? 'ready' : 'unikey-failed';
      if (!state.unikey) state.error = String(text || '').slice(0, 160);
      publish();
      if (state.unikey) poll();
    })
    .catch(function(error){
      state.stage = 'unikey-error';
      state.error = String(error || '');
      publish();
    });
  return 1;
})();
"""
}
