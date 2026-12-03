/* The add page, in its two halves (see add.html).

   With a project in the link, it hands that project to the app and, if nothing answers, says where
   to get the app instead. Without one, it is the documentation a maintainer lands on, and builds the
   badge snippet for them.

   Loaded after script.js so the shared nav, theme, language and copy-button wiring is already in
   place; nothing generated here carries a data-i18n attribute, so switching language never wipes it. */
(function () {
  "use strict";

  var params = new URLSearchParams(window.location.search);
  var project = (params.get("url") || "").trim();

  /* This page's own address, which is what a badge points at. */
  function pageLink(target) {
    var base = window.location.origin + window.location.pathname;
    return base + "?url=" + encodeURIComponent(target);
  }

  /* Absolute, because the badge is loaded from whatever site the README lives on. */
  function badgeLink() {
    return new URL("assets/get-it-on-omnify.svg", window.location.href).href;
  }

  function appLink(target) {
    return "omnify://add?url=" + encodeURIComponent(target);
  }

  /* {host, owner, repo} as read from an address, or null when there is nothing project-shaped in it.
     The app does its own, fuller parsing and is the one that decides what an address really names
     (a bare "owner/repo" with no host is treated as GitHub there too). Only ever used for display
     and for the best-effort icon guess below, never to decide what Omnify itself will do with the
     link. */
  function parseProject(target) {
    var rest = target.replace(/^[a-z][a-z0-9+.-]*:\/\//i, "");
    rest = rest.split("?")[0].split("#")[0];
    var parts = rest.split("/").filter(function (part) {
      return part !== "";
    });
    var host = "";
    if (parts.length && parts[0].indexOf(".") !== -1) host = parts.shift().toLowerCase();
    if (parts.length < 2) return null;
    return { host: host, owner: parts[0], repo: parts[1].replace(/\.git$/i, "") };
  }

  function shortName(target) {
    var project = parseProject(target);
    return project ? project.owner + "/" + project.repo : "";
  }

  /* Reads a string already picked by script.js (see its own translate()), for the one piece of copy
     generated here that needs one: the QR code's accessible description. Not worth exposing script.js's
     own lookup for a single caller; this mirrors it against the same dictionary and the same lang
     attribute script.js already sets on <html> once it has run, which it has by the time this file
     loads (see add.html's script order). */
  function t(key) {
    var lang = document.documentElement.getAttribute("lang") || "en";
    var dict = window.OMNIFY_I18N || {};
    var table = dict[lang] || {};
    if (typeof table[key] === "string") return table[key];
    var fallback = dict.en || {};
    return typeof fallback[key] === "string" ? fallback[key] : "";
  }

  /* ---------- Someone tapped a badge ---------- */

  if (project) {
    var parsed = parseProject(project);
    var ok = document.getElementById("add-ok");
    var invalid = document.getElementById("add-invalid");

    if (!parsed) {
      ok.hidden = true;
      invalid.hidden = false;
    } else {
      document.getElementById("add-target-name").textContent = parsed.repo;

      /* The initial shows immediately so the tile is never empty; the real icon (see icon.js, loaded
         before this) quietly replaces it if and when composing one succeeds, so neither a slow attempt
         nor a project this can't read anything from is ever something the reader waits on or sees
         half-drawn. The tile pulses for exactly as long as that attempt is in flight (see styles.css)
         so the wait itself looks intentional instead of like nothing is happening. */
      var iconEl = document.getElementById("add-target-icon");
      var initialEl = document.getElementById("add-target-initial");
      var imgEl = document.getElementById("add-target-img");
      initialEl.textContent = parsed.repo.charAt(0).toUpperCase();
      if (window.OmnifyComposeIcon) {
        iconEl.classList.add("is-loading");
        window.OmnifyComposeIcon(parsed.host, parsed.owner, parsed.repo).then(function (dataUrl) {
          if (!dataUrl) {
            iconEl.classList.remove("is-loading");
            return;
          }
          imgEl.onload = function () {
            iconEl.classList.remove("is-loading");
            iconEl.classList.add("icon-ready");
          };
          imgEl.src = dataUrl;
        });
      }

      /* Omnify is Android only (see the mode-desktop check in add.html's head): on a phone, the
         block below tries to open it directly; on a desktop, there is nothing to open, so a QR code
         hands the same address to whatever the reader scans it with, landing them on this exact page
         again but on their phone, where this same block runs and takes it from there. */
      if (document.documentElement.classList.contains("mode-desktop")) {
        var qrTarget = document.getElementById("add-qr");
        if (qrTarget && window.qrcode) {
          /* High error correction rather than the library's default, since the mark below covers
             part of the code: a QR can lose up to ~30% of itself to damage or, as here, decoration
             and still read correctly at that level, well above what a centred mark this size costs. */
          var qr = window.qrcode(0, "H");
          qr.addData(pageLink(project));
          qr.make();
          qrTarget.innerHTML = qr.createSvgTag({ scalable: true, alt: t("add.qrAlt") });

          var svg = qrTarget.querySelector("svg");
          if (svg) {
            var size = svg.viewBox.baseVal.width;
            var markSize = size * 0.22;
            var pad = markSize * 0.16;
            var offset = (size - markSize) / 2;
            var svgNs = "http://www.w3.org/2000/svg";

            var backing = document.createElementNS(svgNs, "rect");
            backing.setAttribute("x", offset - pad);
            backing.setAttribute("y", offset - pad);
            backing.setAttribute("width", markSize + pad * 2);
            backing.setAttribute("height", markSize + pad * 2);
            backing.setAttribute("rx", pad * 2);
            backing.setAttribute("fill", "#1a1c1b");
            svg.appendChild(backing);

            var mark = document.createElementNS(svgNs, "image");
            mark.setAttributeNS("http://www.w3.org/1999/xlink", "href", "assets/omnify-logo.svg");
            mark.setAttribute("href", "assets/omnify-logo.svg");
            mark.setAttribute("x", offset);
            mark.setAttribute("y", offset);
            mark.setAttribute("width", markSize);
            mark.setAttribute("height", markSize);
            svg.appendChild(mark);
          }
        }
      } else {
        var link = appLink(project);
        var button = document.getElementById("add-open-btn");
        var fallback = document.getElementById("add-fallback");

        /* A real href rather than a click handler, so opening the app is an ordinary navigation the
           reader asked for. That is the one form a browser never second-guesses, and it keeps working
           with this script disabled entirely. */
        button.href = link;

        /* The app coming to the front puts this page in the background. Watched so a link that worked
           is never followed by a message telling its reader it didn't.

           Deliberately only the two signals that mean this page genuinely stopped being on screen. A
           plain window blur was tried and dropped: it also fires for things that are none of this
           page's business, and every false positive here silently withholds the download link from
           someone who does not have the app, which is the one reader this page has to serve. */
        var opened = false;
        function markOpened() {
          opened = true;
        }
        document.addEventListener("visibilitychange", function () {
          if (document.hidden) markOpened();
        });
        window.addEventListener("pagehide", markOpened);

        /* Tried once unasked, since tapping the badge already said what the reader wants, but through
           a throwaway frame rather than by navigating this page. Sending the page itself to a scheme
           nothing answers can strand it on a browser error, which would take away the very fallback
           below that this page exists to offer. A frame can only fail quietly, and where the browser
           declines to act on it at all, the button is unaffected. */
        try {
          var probe = document.createElement("iframe");
          probe.hidden = true;
          probe.setAttribute("aria-hidden", "true");
          probe.style.display = "none";
          probe.src = link;
          document.body.appendChild(probe);
          window.setTimeout(function () {
            if (probe.parentNode) probe.parentNode.removeChild(probe);
          }, 1500);
        } catch (ignored) {
          /* No frame, no attempt: the button below is the reliable path either way. */
        }

        /* Worded as a question rather than a verdict, because a browser that quietly refused the
           attempt above is indistinguishable here from one where the app simply isn't installed.
           Either way, where to get Omnify is the useful thing to show. Held back while the reader may
           still be looking at the app, and pushed back again whenever they ask to open it. */
        var reveal;
        function armFallback() {
          window.clearTimeout(reveal);
          reveal = window.setTimeout(function () {
            if (!opened && !document.hidden) fallback.hidden = false;
          }, 2500);
        }
        button.addEventListener("click", function () {
          opened = false;
          fallback.hidden = true;
          armFallback();
        });
        armFallback();
      }
    }
  }

  /* ---------- A maintainer wants a badge ---------- */

  var input = document.getElementById("gen-input");
  if (input) {
    var snippets = document.getElementById("gen-snippets");
    var empty = document.getElementById("gen-empty");
    var preview = document.getElementById("gen-preview");
    var markdown = document.getElementById("gen-md");
    var html = document.getElementById("gen-html");

    var refresh = function () {
      var value = input.value.trim();
      var usable = value !== "" && shortName(value) !== "";

      snippets.hidden = !usable;
      preview.hidden = !usable;
      empty.hidden = usable;
      if (!usable) return;

      var page = pageLink(value);
      var badge = badgeLink();

      markdown.textContent = "[![Get it on Omnify](" + badge + ")](" + page + ")";
      /* Neither form carries a size: the badge asset's own width and height are already the size a
         README wants, so both snippets land at 140x56. Markdown has nowhere to put a height, so any
         sizing here would only make the two forms disagree. */
      html.textContent =
        '<a href="' + page + '"><img src="' + badge + '" alt="Get it on Omnify"></a>';
      preview.href = page;
    };

    input.addEventListener("input", refresh);
    refresh();
  }
})();
