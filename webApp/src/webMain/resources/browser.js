(() => {
    const prefix = "#/publication/";
    const browserLanguages = navigator.languages;
    let selectedLanguage = null;
    Object.defineProperty(navigator, "languages", {
        configurable: true,
        get: () => selectedLanguage ? [selectedLanguage] : browserLanguages
    });

    window.openaire = {
        language(value) {
            if (selectedLanguage !== value) {
                selectedLanguage = value;
                window.dispatchEvent(new Event("languagechange"));
            }
        },
        route() {
            if (!location.hash.startsWith(prefix)) return null;
            try {
                return decodeURIComponent(location.hash.slice(prefix.length)) || null;
            } catch {
                return null;
            }
        },
        push(id) {
            history.pushState({openaire: true}, "", prefix + encodeURIComponent(id));
        },
        back() {
            if (!history.state?.openaire) return false;
            history.back();
            return true;
        },
        clear() {
            history.replaceState(null, "", location.pathname + location.search);
        },
        observe(callback) {
            window.addEventListener("popstate", callback);
            window.addEventListener("hashchange", callback);
            return callback;
        },
        unobserve(callback) {
            window.removeEventListener("popstate", callback);
            window.removeEventListener("hashchange", callback);
        },
        download(name, text) {
            const url = URL.createObjectURL(new Blob([text], {type: "text/plain;charset=utf-8"}));
            const link = document.createElement("a");
            try {
                link.href = url;
                link.download = name;
                document.body.append(link);
                link.click();
            } finally {
                link.remove();
                setTimeout(() => URL.revokeObjectURL(url), 1000);
            }
        }
    };

    if (document.querySelector('meta[name="openaire-offline"]') && "serviceWorker" in navigator) {
        navigator.serviceWorker.register("./service-worker.js", {updateViaCache: "none"})
            .catch(error => console.warn(error));
    }
})();
