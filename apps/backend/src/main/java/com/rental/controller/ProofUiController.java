package com.rental.controller;

import com.rental.dto.SuccessResponse;
import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/scan")
public class ProofUiController {

    @Autowired private RentalService rentalService;

    @PostMapping(value = "/proof/{itemId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.TEXT_HTML_VALUE)
    public String uploadProof(@PathVariable Long itemId,
                              @RequestParam("photo") MultipartFile photo,
                              @RequestParam(value="signature", required=false) MultipartFile signature) {

        String code = "/scan/proof/" + itemId;
        ResponseEntity<SuccessResponse> resp = rentalService.uploadProofByCode(code, photo, signature);
        return htmlFrom(resp, "Upload Proof");
    }

    private String htmlFrom(ResponseEntity<SuccessResponse> resp, String title) {
        int code = resp.getStatusCode().value();
        String msg = (resp.getBody() != null && resp.getBody().getMessage() != null)
                ? esc(resp.getBody().getMessage())
                : reasonPhrase(resp);

        String face = code >= 200 && code < 300 ? "✅" : (code >= 400 && code < 500 ? "⚠️" : "❌");

        String thumbs = "";
        Object data = resp.getBody() != null ? resp.getBody().getData() : null;
        if (data instanceof Map<?,?> m) {
            String photoUrl = str(m.get("photoUrl"));
            String sigUrl   = str(m.get("signatureUrl"));
            String itemId   = str(m.get("itemId"));
            String product  = str(m.get("productName"));
            String rows = rows(
                    row("Item", isEmpty(itemId) ? null : "#"+itemId),
                    row("Product", product)
            );
            String images = """
                <div class="grid">
                  %s
                  %s
                </div>
            """.formatted(
                    isEmpty(photoUrl) ? "" : thumb("Photo", photoUrl),
                    isEmpty(sigUrl)   ? "" : thumb("Signature", sigUrl)
            );
            thumbs = """
                <div class="summary">
                  %s
                </div>
                %s
            """.formatted(rows, images);
        }

//        String inner = """
//            <h2 class="title">%s %s</h2>
//            <p>%s</p>
//            %s
//            <p class="footer"><a href="/scan">Done</a></p>
//        """.formatted(face, esc(title), msg, thumbs);
        
        String inner = """
                <h2 class="title">%s %s</h2>
                <p>%s</p>
                %s
            """.formatted(face, esc(title), msg, thumbs);

        return shell(title, inner);
    }

    private static String thumb(String label, String url) {
        return """
          <figure class="thumb">
            <img src="%s" alt="%s">
            <figcaption>%s</figcaption>
          </figure>
        """.formatted(esc(url), esc(label), esc(label));
    }

    private static String row(String label, String value) {
        if (value == null || value.isBlank()) return "";
        return """
            <div class="row">
              <div class="k">%s</div>
              <div class="v">%s</div>
            </div>
        """.formatted(esc(label), esc(value));
    }

    private static String rows(String... rows) {
        StringBuilder sb = new StringBuilder();
        for (String r : rows) if (r != null && !r.isBlank()) sb.append(r);
        return sb.toString();
    }

    private static String reasonPhrase(ResponseEntity<?> resp) {
        HttpStatus hs = HttpStatus.resolve(resp.getStatusCode().value());
        return (hs != null) ? hs.getReasonPhrase() : ("Status " + resp.getStatusCode().value());
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static boolean isEmpty(String s){ return s == null || s.isBlank(); }

    private static String esc(String s){
        return s==null?"":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
    
 // ...existing code...
    private static String shell(String title, String inner){
        String tpl = """
    <!doctype html><html lang="en"><head>
    <meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
    <title>${TITLE}</title>
    <style>
     :root{
       --bg:#0b0f19; --card:#111827; --muted:#9aa4b2; --border:#1f2937; --ink:#e6e6e6; --ink-soft:#cfd6df; --brand:#2563eb; --brand-soft:#93c5fd;
     }
     *{box-sizing:border-box}
     body{font-family:system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif;margin:0;background:var(--bg);color:var(--ink);display:flex;min-height:100vh}
     main{margin:auto;max-width:720px;padding:24px}
     .card{background:var(--card);border:1px solid var(--border);border-radius:16px;padding:20px;box-shadow:0 10px 30px rgba(0,0,0,.25)}
     .title{margin:0 0 8px 0}
     .muted{color:var(--muted);margin:6px 0 16px}
     a{color:var(--brand-soft);text-decoration:none}
     a:hover{text-decoration:underline}
     button{background:var(--brand);color:white;border:0;border-radius:10px;padding:10px 16px;font-weight:600;cursor:pointer}
     button:focus{outline:2px solid var(--brand-soft)}
     .summary{display:grid;grid-template-columns:1fr;gap:8px;margin:14px 0}
     .row{display:grid;grid-template-columns:140px 1fr;gap:10px;background:#0b1220;border:1px solid #334155;border-radius:10px;padding:10px}
     .k{color:var(--ink-soft)}
     .v{font-weight:600}
     .footer{margin-top:16px}
     .grid{display:grid;grid-template-columns:1fr;gap:12px;margin-top:12px}
     .thumb{background:#0b1220;border:1px solid #334155;border-radius:10px;padding:10px}
     .thumb img{width:100%;height:auto;border-radius:8px;display:block}
     .thumb figcaption{color:var(--ink-soft);font-size:.9rem;margin-top:6px;text-align:center}
     @media (min-width:640px){ .summary{grid-template-columns:1fr 1fr} .grid{grid-template-columns:1fr 1fr} }
    </style></head>
    <body><main><div class="card">${CONTENT}</div></main></body></html>
    """;
        return tpl.replace("${TITLE}", esc(title))
                  .replace("${CONTENT}", inner);
    }
    // ...existing code...

//    private static String shell(String title, String inner){
//        return """
//<!doctype html><html lang="en"><head>
//<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
//<title>%s</title>
//<style>
// :root{
//   --bg:#0b0f19; --card:#111827; --muted:#9aa4b2; --border:#1f2937; --ink:#e6e6e6; --ink-soft:#cfd6df; --brand:#2563eb; --brand-soft:#93c5fd;
// }
// *{box-sizing:border-box}
// body{font-family:system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif;margin:0;background:var(--bg);color:var(--ink);display:flex;min-height:100vh}
// main{margin:auto;max-width:720px;padding:24px}
// .card{background:var(--card);border:1px solid var(--border);border-radius:16px;padding:20px;box-shadow:0 10px 30px rgba(0,0,0,.25)}
// .title{margin:0 0 8px 0}
// .muted{color:var(--muted);margin:6px 0 16px}
// a{color:var(--brand-soft);text-decoration:none}
// a:hover{text-decoration:underline}
// button{background:var(--brand);color:white;border:0;border-radius:10px;padding:10px 16px;font-weight:600;cursor:pointer}
// .summary{display:grid;grid-template-columns:1fr;gap:8px;margin:14px 0}
// .row{display:grid;grid-template-columns:140px 1fr;gap:10px;background:#0b1220;border:1px solid #334155;border-radius:10px;padding:10px}
// .k{color:var(--ink-soft)}
// .v{font-weight:600}
// .footer{margin-top:16px}
// .grid{display:grid;grid-template-columns:1fr;gap:12px;margin-top:12px}
// .thumb{background:#0b1220;border:1px solid #334155;border-radius:10px;padding:10px}
// .thumb img{width:100%;height:auto;border-radius:8px;display:block}
// .thumb figcaption{color:var(--ink-soft);font-size:.9rem;margin-top:6px;text-align:center}
// @media (min-width:640px){ .summary{grid-template-columns:1fr 1fr} .grid{grid-template-columns:1fr 1fr} }
//</style></head>
//<body><main><div class="card">%s</div></main></body></html>
//""".formatted(esc(title), inner);
//    }
}


//============================================================

//package com.rental.controller;
//
//import com.rental.dto.SuccessResponse;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.*;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//
//@RestController
//@RequestMapping("/scan")
//public class ProofUiController {
//
//    @Autowired private RentalService rentalService;
//
//    @PostMapping(value = "/proof/{itemId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.TEXT_HTML_VALUE)
//    public String uploadProof(@PathVariable Long itemId,
//                              @RequestParam("photo") MultipartFile photo,
//                              @RequestParam(value="signature", required=false) MultipartFile signature) {
//
//        String code = "/scan/proof/" + itemId;
//        ResponseEntity<SuccessResponse> resp = rentalService.uploadProofByCode(code, photo, signature);
//        return htmlFrom(resp, "Upload Proof");
//    }
//
//    private String htmlFrom(ResponseEntity<SuccessResponse> resp, String title) {
//        int code = resp.getStatusCode().value();
//        String msg = (resp.getBody() != null && resp.getBody().getMessage() != null)
//                ? esc(resp.getBody().getMessage())
//                : reasonPhrase(resp);
//
//        return shell(title, "<h2>"+(code>=200&&code<300?"✅":"⚠️")+" "+title+
//                "</h2><p>"+msg+"</p><p><a href=\"/scan\">Done</a></p>");
//    }
//
//    // ---------- Tiny helpers ----------
//
//    private static String reasonPhrase(ResponseEntity<?> resp) {
//        HttpStatus hs = HttpStatus.resolve(resp.getStatusCode().value());
//        return (hs != null) ? hs.getReasonPhrase() : ("Status " + resp.getStatusCode().value());
//    }
//
//    private static String esc(String s){
//        return s==null?"":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
//    }
//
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
//</style></head>
//<body><main><div class="card">%s</div></main></body></html>
//""".formatted(esc(title), inner);
//    }
//}
