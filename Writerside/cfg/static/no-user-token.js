// The front end sets a userToken cookie on every visit. The site asks no visitor for consent,
// so it keeps no identifier either: this drops that one cookie and lets every other write through.
// Loaded from cfg/head.html with src, because the site's content security policy (script-src 'self')
// does not run inline scripts.
(function () {
    var real = Object.getOwnPropertyDescriptor(Document.prototype, "cookie");
    if (!real || !real.set) return;
    Object.defineProperty(document, "cookie", {
        configurable: true,
        get: function () { return real.get.call(document); },
        set: function (value) {
            if (/^\s*userToken\s*=/.test(value)) return;
            real.set.call(document, value);
        }
    });
})();
