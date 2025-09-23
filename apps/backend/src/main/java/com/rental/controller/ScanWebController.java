package com.rental.controller;

import com.rental.dto.BarcodeScanRequest;
import com.rental.dto.SuccessResponse;
import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/scan")
public class ScanWebController {

    @Autowired private RentalService rentalService;

    @GetMapping(value = "/dispatch/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
    public String dispatch(@PathVariable Long itemId) {
        String code = "/scan/dispatch/" + itemId;
        ResponseEntity<SuccessResponse> resp = rentalService.scanDispatchByCode(code);
        return htmlFrom(resp, "Dispatch", "dispatch");
    }

    @GetMapping(value = "/pickup/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
    public String pickup(@PathVariable Long itemId) {
        String code = "/scan/pickup/" + itemId;
        BarcodeScanRequest req = new BarcodeScanRequest();
        req.setCode(code);
        ResponseEntity<SuccessResponse> resp = rentalService.scanStorePickupByCode(req);
        return htmlFrom(resp, "Store Pickup", "pickup");
    }
    
    @GetMapping(value = "/proof/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
    public String showProofForm(@PathVariable Long itemId) {
        return shell("Upload Proof", """
            <h2 class="title">Delivery Proof</h2>
            <p class="muted">Attach a photo and optional signature, then submit.</p>
            <form action="/scan/proof/%s" method="post" enctype="multipart/form-data">
              <div class="row"><div class="k">Photo</div><div class="v"><input type="file" name="photo" accept="image/*" required></div></div>
              <div class="row"><div class="k">Signature</div><div class="v"><input type="file" name="signature" accept="image/*"></div></div>
              <div style="margin-top:12px"><button type="submit">Upload</button></div>
            </form>
        """.formatted(itemId));
    }
    
    @PostMapping(value = "/proof/{itemId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.TEXT_HTML_VALUE)
    public String uploadProof(@PathVariable Long itemId,
                              @RequestParam("photo") MultipartFile photo,
                              @RequestParam(value = "signature", required = false) MultipartFile signature) {
        String code = "/scan/proof/" + itemId; // URL-backed barcode code
        ResponseEntity<SuccessResponse> resp = rentalService.uploadProofByCode(code, photo, signature);
        return htmlFrom(resp, "Upload Proof", "proof");
    }

    
    @GetMapping(value = "/return/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
    public String ret(@PathVariable Long itemId) {
        String code = "/scan/return/" + itemId;
        ResponseEntity<SuccessResponse> resp = rentalService.scanReturnByCode(code);
        return htmlFrom(resp, "Return", "return");
    }

    private String htmlFrom(ResponseEntity<SuccessResponse> resp, String title, String mode) {
        int code = resp.getStatusCode().value();
        String msg = (resp.getBody() != null && resp.getBody().getMessage() != null)
                ? esc(resp.getBody().getMessage())
                : reasonPhrase(resp);

        String face = code >= 200 && code < 300 ? "✅" : (code >= 400 && code < 500 ? "⚠️" : "❌");

        String essentials = summarizeForDisplay(resp.getBody() != null ? resp.getBody().getData() : null, mode);

        String inner = """
            <h2 class="title">%s %s</h2>
            <p>%s</p>
            %s
        """.formatted(face, esc(title), msg, essentials);

        return shell(title, inner);
    }

    @SuppressWarnings("unchecked")
    private String summarizeForDisplay(Object data, String mode) {
        if (!(data instanceof java.util.Map<?,?> raw)) return "";
        var map = (java.util.Map<String,Object>) raw;

        String itemId        = str(map.get("itemId"));
        String productName   = str(map.get("productName"));
        String qty           = str(map.get("quantity"));
        String status        = str(map.get("status"));
        String option        = str(map.get("deliveryOption"));
        String slot          = str(map.get("timeSlot"));
        String rentalDate    = str(map.get("rentalDate"));
        String returnDate    = str(map.get("returnDate"));

        String addressLine = "";
        Object addrObj = map.get("address");
        if (addrObj instanceof java.util.Map<?,?> a) {
            addressLine = joinAddress((java.util.Map<String,Object>) a);
        }
        String storeLine = "";
        Object storeObj = map.get("store");
        if (storeObj instanceof java.util.Map<?,?> s) {
            var smap = (java.util.Map<String,Object>) s;
            String nm = str(smap.get("name"));
            String ad = str(smap.get("address"));
            storeLine = joinNonEmpty(nm, ad);
        }
        String common = rows(
                row("Item", "#"+ itemId),
                row("Product", productName),
                row("Qty", qty),
                row("Status", status)
        );
        String extra = switch (mode) {
            case "dispatch" -> rows(
                    row("Delivery", option),
                    row("Window", slot),
                    row("Address", addressLine),
                    row("Rental", dates(rentalDate, returnDate))
            );
            case "pickup" -> rows(
                    row("Pickup at", storeLine),
                    row("Rental", dates(rentalDate, returnDate))
            );
            case "return" -> rows(
                    row("Rental", dates(rentalDate, returnDate))
            );
            default -> "";
        };

        return """
            <div class="summary">
              %s
              %s
            </div>
        """.formatted(common, extra);
    }

    private static String dates(String from, String to) {
        if (isEmpty(from) && isEmpty(to)) return "";
        if (isEmpty(to)) return from;
        if (isEmpty(from)) return to;
        return from + " → " + to;
    }

    private static String joinAddress(java.util.Map<String,Object> a) {
        String street = str(a.get("street"));
        String city   = str(a.get("city"));
        String state  = str(a.get("state"));
        String zip    = str(a.get("zip"));
        return joinNonEmpty(street, joinNonEmpty(city, joinNonEmpty(state, zip)));
    }

    private static String joinNonEmpty(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!isEmpty(p)) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(esc(p));
            }
        }
        return sb.toString();
    }

    private static String row(String label, String value) {
        if (isEmpty(value)) return "";
        return """
            <div class="row">
              <div class="k">%s</div>
              <div class="v">%s</div>
            </div>
        """.formatted(esc(label), esc(value));
    }

    private static String rows(String... rows) {
        StringBuilder sb = new StringBuilder();
        for (String r : rows) if (!isEmpty(r)) sb.append(r);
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

    private static String shell(String title, String inner){
        return """
<!doctype html><html lang="en"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>%s</title>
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
 .summary{display:grid;grid-template-columns:1fr;gap:8px;margin-top:14px}
 .row{display:grid;grid-template-columns:140px 1fr;gap:10px;background:#0b1220;border:1px solid #334155;border-radius:10px;padding:10px}
 .k{color:var(--ink-soft)}
 .v{font-weight:600}
 @media (min-width:640px){ .summary{grid-template-columns:1fr 1fr} }
</style></head>
<body><main><div class="card">%s</div></main></body></html>
""".formatted(esc(title), inner);
    }
}


//======================================

//package com.rental.controller;
//
//import com.rental.dto.BarcodeScanRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.*;
//import org.springframework.web.bind.annotation.*;
//
///**
// * Minimal HTML receipts for scan flows:
// * - /scan/dispatch/{itemId}
// * - /scan/pickup/{itemId}
// * - /scan/return/{itemId}
// * - /scan/proof/{itemId} (GET form only; POST handled by ProofUiController)
// *
// * Intentionally shows only essential fields so drivers/store staff see a clean page.
// */
//@RestController
//@RequestMapping("/scan")
//public class ScanWebController {
//
//    @Autowired private RentalService rentalService;
//
//    // When a barcode URL is opened on a phone or scanner, these endpoints run the action and return a compact HTML receipt.
//
//    @GetMapping(value = "/dispatch/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
//    public String dispatch(@PathVariable Long itemId) {
//        String code = "/scan/dispatch/" + itemId;
//        ResponseEntity<SuccessResponse> resp = rentalService.scanDispatchByCode(code);
//        return htmlFrom(resp, "Dispatch", "dispatch");
//    }
//
//    @GetMapping(value = "/pickup/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
//    public String pickup(@PathVariable Long itemId) {
//        String code = "/scan/pickup/" + itemId;
//        BarcodeScanRequest req = new BarcodeScanRequest();
//        req.setCode(code);
//        ResponseEntity<SuccessResponse> resp = rentalService.scanStorePickupByCode(req);
//        return htmlFrom(resp, "Store Pickup", "pickup");
//    }
//
//    @GetMapping(value = "/return/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
//    public String ret(@PathVariable Long itemId) {
//        String code = "/scan/return/" + itemId;
//        ResponseEntity<SuccessResponse> resp = rentalService.scanReturnByCode(code);
//        return htmlFrom(resp, "Return", "return");
//    }
//
//    @GetMapping(value = "/proof/{itemId}", produces = MediaType.TEXT_HTML_VALUE)
//    public String proofGet(@PathVariable Long itemId) {
//        // Minimal form: only mandatory/optional inputs, with a cleaner UI.
//        String form = """
//            <h2 class="title">Upload Delivery Proof</h2>
//            <p class="muted">Attach a clear photo. Signature is optional.</p>
//            <form method="post" action="/scan/proof/%d" enctype="multipart/form-data" class="stack">
//              <label class="field">
//                <span>Photo (required)</span>
//                <input type="file" name="photo" accept="image/*" required>
//              </label>
//              <label class="field">
//                <span>Signature (optional)</span>
//                <input type="file" name="signature" accept="image/*">
//              </label>
//              <button type="submit">Upload</button>
//            </form>
//            <p class="footer"><a href="/scan">Back</a></p>
//        """.formatted(itemId);
//        return shell("Upload Proof", form);
//    }
//
//    // ---------- Receipt rendering (minimal fields) ----------
//
//    private String htmlFrom(ResponseEntity<SuccessResponse> resp, String title, String mode) {
//        int code = resp.getStatusCode().value();
//        String msg = (resp.getBody() != null && resp.getBody().getMessage() != null)
//                ? esc(resp.getBody().getMessage())
//                : reasonPhrase(resp);
//
//        String face = code >= 200 && code < 300 ? "✅" : (code >= 400 && code < 500 ? "⚠️" : "❌");
//
//        String essentials = summarizeForDisplay(resp.getBody() != null ? resp.getBody().getData() : null, mode);
//
//        String inner = """
//            <h2 class="title">%s %s</h2>
//            <p>%s</p>
//            %s
//            <p class="footer"><a href="/scan">Scan another</a></p>
//        """.formatted(face, esc(title), msg, essentials);
//
//        return shell(title, inner);
//    }
//
//    @SuppressWarnings("unchecked")
//    private String summarizeForDisplay(Object data, String mode) {
//        if (!(data instanceof java.util.Map<?,?> raw)) return "";
//        var map = (java.util.Map<String,Object>) raw;
//
//        String itemId        = str(map.get("itemId"));
//        String productName   = str(map.get("productName"));
//        String qty           = str(map.get("quantity"));
//        String status        = str(map.get("status"));
//        String option        = str(map.get("deliveryOption"));
//        String slot          = str(map.get("timeSlot"));
//        String rentalDate    = str(map.get("rentalDate"));
//        String returnDate    = str(map.get("returnDate"));
//
//        // address or store (only show one, whichever applies)
//        String addressLine = "";
//        Object addrObj = map.get("address");
//        if (addrObj instanceof java.util.Map<?,?> a) {
//            addressLine = joinAddress((java.util.Map<String,Object>) a);
//        }
//        String storeLine = "";
//        Object storeObj = map.get("store");
//        if (storeObj instanceof java.util.Map<?,?> s) {
//            var smap = (java.util.Map<String,Object>) s;
//            String nm = str(smap.get("name"));
//            String ad = str(smap.get("address"));
//            storeLine = joinNonEmpty(nm, ad);
//        }
//
//        // Common compact rows
//        String common = rows(
//                row("Item", "#"+ itemId),
//                row("Product", productName),
//                row("Qty", qty),
//                row("Status", status)
//        );
//
//        // Mode-specific essentials
//        String extra = switch (mode) {
//            case "dispatch" -> rows(
//                    row("Delivery", option),
//                    row("Window", slot),
//                    row("Address", addressLine),
//                    row("Rental", dates(rentalDate, returnDate))
//            );
//            case "pickup" -> rows(
//                    row("Pickup at", storeLine),
//                    row("Rental", dates(rentalDate, returnDate))
//            );
//            case "return" -> rows(
//                    row("Rental", dates(rentalDate, returnDate))
//            );
//            default -> "";
//        };
//
//        return """
//            <div class="summary">
//              %s
//              %s
//            </div>
//        """.formatted(common, extra);
//    }
//
//    private static String dates(String from, String to) {
//        if (isEmpty(from) && isEmpty(to)) return "";
//        if (isEmpty(to)) return from;
//        if (isEmpty(from)) return to;
//        return from + " → " + to;
//    }
//
//    private static String joinAddress(java.util.Map<String,Object> a) {
//        String street = str(a.get("street"));
//        String city   = str(a.get("city"));
//        String state  = str(a.get("state"));
//        String zip    = str(a.get("zip"));
//        return joinNonEmpty(street, joinNonEmpty(city, joinNonEmpty(state, zip)));
//    }
//
//    private static String joinNonEmpty(String... parts) {
//        StringBuilder sb = new StringBuilder();
//        for (String p : parts) {
//            if (!isEmpty(p)) {
//                if (sb.length() > 0) sb.append(", ");
//                sb.append(esc(p));
//            }
//        }
//        return sb.toString();
//    }
//
//    private static String row(String label, String value) {
//        if (isEmpty(value)) return "";
//        return """
//            <div class="row">
//              <div class="k">%s</div>
//              <div class="v">%s</div>
//            </div>
//        """.formatted(esc(label), esc(value));
//    }
//
//    private static String rows(String... rows) {
//        StringBuilder sb = new StringBuilder();
//        for (String r : rows) if (!isEmpty(r)) sb.append(r);
//        return sb.toString();
//    }
//
//    // ---------- Tiny helpers ----------
//
//    private static String reasonPhrase(ResponseEntity<?> resp) {
//        HttpStatus hs = HttpStatus.resolve(resp.getStatusCode().value());
//        return (hs != null) ? hs.getReasonPhrase() : ("Status " + resp.getStatusCode().value());
//    }
//
//    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
//    private static boolean isEmpty(String s){ return s == null || s.isBlank(); }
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
// button:focus{outline:2px solid var(--brand-soft)}
// .summary{display:grid;grid-template-columns:1fr;gap:8px;margin-top:14px}
// .row{display:grid;grid-template-columns:140px 1fr;gap:10px;background:#0b1220;border:1px solid #334155;border-radius:10px;padding:10px}
// .k{color:var(--ink-soft)}
// .v{font-weight:600}
// .footer{margin-top:16px}
// .stack{display:flex;flex-direction:column;gap:12px;margin-top:10px}
// .field{display:flex;flex-direction:column;gap:6px}
// input[type=file]{padding:8px;border-radius:10px;border:1px solid #334155;background:#0b1220;color:var(--ink)}
// @media (min-width:640px){ .summary{grid-template-columns:1fr 1fr} }
//</style></head>
//<body><main><div class="card">%s</div></main></body></html>
//""".formatted(esc(title), inner);
//    }
//}
