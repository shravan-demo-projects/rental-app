//package com.rental.controller;
//
//import org.springframework.http.MediaType;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/scan")
//public class ScanUiController {
//	
//    @GetMapping(produces = MediaType.TEXT_HTML_VALUE)
//    public String home() {
//        return shell("Scan", """
//                <h2>Scan Portal</h2>
//                <p>Use the printed barcodes on your pick-list or the customer’s email. When scanned on a phone,
//                the link will open here and the status will update automatically.</p>
//                <ul>
//                  <li><code>/scan/dispatch/{itemId}</code> – mark item Out for Delivery + issues Return barcode</li>
//                  <li><code>/scan/pickup/{itemId}</code> – mark item Picked Up (store)</li>
//                  <li><code>/scan/return/{itemId}</code> – mark item Returned &amp; Closed</li>
//                  <li><code>/scan/proof/{itemId}</code> – upload delivery proof (photo/signature)</li>
//                </ul>
//                """);
//    }
//    private static String esc(String s){
//        return s==null?"":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
//    }
//    private static String shell(String title, String inner){
//        return """
//<!doctype html><html lang="en"><head>
//<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
//<title>%s</title>
//<style>
// body{font-family:system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif;margin:0;background:#0b0f19;color:#e6e6e6;display:flex;min-height:100vh}
// main{margin:auto;max-width:720px;padding:24px}
// .card{background:#111827;border:1px solid #1f2937;border-radius:16px;padding:18px}
// a{color:#93c5fd}
// button{background:#2563eb;color:white;border:0;border-radius:10px;padding:10px 16px}
// input,select{padding:8px;border-radius:10px;border:1px solid #334155;background:#0b1220;color:#e6e6e6}
//</style></head>
//<body><main><div class="card">%s</div></main></body></html>
//""".formatted(esc(title), inner);
//    }
//}


//=================================================

//package com.rental.controller;
//
//import org.springframework.http.MediaType;
//import org.springframework.stereotype.Controller;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.ResponseBody;
//
//@Controller
//public class ScanUiController {
//
//    @GetMapping(value = "/scan", produces = MediaType.TEXT_HTML_VALUE)
//    @ResponseBody
//    public String scanPage() {
//        return """
//<!doctype html>
//<html lang="en">
//<head>
//  <meta charset="utf-8">
//  <title>Driver Scan</title>
//  <meta name="viewport" content="width=device-width,initial-scale=1">
//  <style>
//    *{box-sizing:border-box}
//    body{font-family:system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif;margin:0;background:#0b0f19;color:#e6e6e6;display:flex;flex-direction:column;min-height:100vh}
//    header{padding:14px 16px;background:#121826;border-bottom:1px solid #1f2937}
//    main{flex:1;display:flex;flex-direction:column;gap:12px;align-items:center;padding:16px}
//    #preview{position:relative;width:min(720px,95vw);aspect-ratio:16/9;background:#0f172a;border-radius:12px;overflow:hidden;border:1px solid #1f2937}
//    #overlay{position:absolute;inset:0;box-shadow:0 0 0 9999px rgba(0,0,0,.35);outline:2px dashed #8b5cf6;outline-offset:-12px;border-radius:10px;margin:10%}
//    .status{font-size:14px;color:#cbd5e1;text-align:center}
//    .manual{margin-top:8px;display:flex;gap:8px;flex-wrap:wrap;justify-content:center}
//    input[type=text]{padding:10px;border:1px solid #334155;border-radius:8px;background:#0f172a;color:#e2e8f0;min-width:260px}
//    button{padding:10px 14px;border:0;border-radius:10px;background:#8b5cf6;color:white;cursor:pointer}
//    button:disabled{opacity:.6;cursor:not-allowed}
//    footer{padding:10px 16px;color:#94a3b8;font-size:12px;border-top:1px solid #1f2937;text-align:center}
//  </style>
//</head>
//<body>
//<header><b>Driver Scan</b></header>
//<main>
//  <div id="preview"></div>
//  <div id="overlay"></div>
//  <div class="status" id="msg">Point the camera at the <b>Code-128</b> label. You can also type the code below.</div>
//  <div class="manual">
//    <input id="manual" type="text" placeholder="Enter code (letters & numbers)">
//    <button id="go">Open</button>
//  </div>
//</main>
//<footer>Camera runs locally in your browser · Code-128 only</footer>
//
//<script src="https://cdnjs.cloudflare.com/ajax/libs/quagga/0.12.1/quagga.min.js" integrity="sha512-U8rQ3KQKcZ5k1Y9QMh0DkZ8mJ2yHW3oEtq1cKn8uQq0qzP2qFJ+Z0EhQ4hHc3RZc4f8Qm9CjZy8lQ2bq4QJL4g==" crossorigin="anonymous" referrerpolicy="no-referrer"></script>
//<script>
//(function(){
//  var redirected = false;
//  var msgEl = document.getElementById('msg');
//
//  function goto(code){
//    window.location.href = '/r/go/' + encodeURIComponent(code);
//  }
//
//  function isLikelyCode(s){
//    return /^[A-Z0-9\\-]{6,}$/.test(s); // adapt if your alphabet differs
//  }
//
//  function handlePayload(text){
//    if(redirected) return;
//    var t = (text||'').trim().toUpperCase();
//    if(!t){ msgEl.textContent = 'Nothing scanned.'; return; }
//    if(isLikelyCode(t)){ redirected = true; goto(t); return; }
//    msgEl.textContent = 'Unrecognized data. Expect an alphanumeric Code-128 value.';
//  }
//
//  function start(){
//    Quagga.init({
//      inputStream : { type:"LiveStream", target: document.querySelector('#preview'), constraints:{ facingMode:"environment" }},
//      decoder : { readers:["code_128_reader"] },
//      locate:true,
//      locator:{ halfSample:true, patchSize:"medium" }
//    }, function(err){
//      if(err){ msgEl.textContent = 'Camera error: ' + err; console.error(err); return; }
//      Quagga.start();
//      msgEl.textContent = 'Camera ready — scan a Code-128 barcode…';
//    });
//
//    Quagga.onDetected(function(result){
//      if(!result || !result.codeResult || !result.codeResult.code) return;
//      var code = result.codeResult.code;
//      msgEl.textContent = 'Read: ' + code + ' — opening…';
//      Quagga.stop();
//      handlePayload(code);
//    });
//  }
//
//  if(navigator.mediaDevices && navigator.mediaDevices.getUserMedia){ start(); }
//  else { msgEl.textContent = 'This browser cannot access the camera. Use Chrome/Safari on a phone.'; }
//
//  document.getElementById('go').addEventListener('click', function(){
//    handlePayload(document.getElementById('manual').value);
//  });
//})();
//</script>
//</body>
//</html>
//""";
//    }
//}
