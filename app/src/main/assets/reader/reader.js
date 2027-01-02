(() => {
  let host = null;
  const close = () => {
    host.remove();
    host = null;
    document.documentElement.style.overflow = "";
  };
  const open = () => {
    const article = new Readability(document.cloneNode(true)).parse();
    if (!article || !article.content) return false;
    const parsed = new DOMParser().parseFromString(article.content, "text/html");
    parsed.querySelectorAll("script,style,iframe,object,embed,form").forEach((n) => n.remove());
    parsed.querySelectorAll("*").forEach((n) => {
      for (const a of [...n.attributes]) {
        if (a.name.startsWith("on") || /^\s*javascript:/i.test(a.value)) n.removeAttribute(a.name);
      }
    });
    host = document.createElement("div");
    const root = host.attachShadow({ mode: "closed" });
    const style = document.createElement("style");
    style.textContent =
      ".page{position:fixed;inset:0;z-index:2147483647;overflow:auto;background:#fbf7ef;color:#222;" +
      "font:19px/1.65 serif;padding:20px}img,video{max-width:100%;height:auto}pre,table{overflow:auto;max-width:100%}" +
      "button{font:16px sans-serif;padding:8px 16px}" +
      "@media(prefers-color-scheme:dark){.page{background:#161616;color:#ddd}a{color:#9bc1ff}}";
    const page = document.createElement("div");
    page.className = "page";
    const button = document.createElement("button");
    button.textContent = "✕";
    button.onclick = close;
    const title = document.createElement("h1");
    title.textContent = article.title || document.title;
    page.append(button, title, ...parsed.body.childNodes);
    root.append(style, page);
    document.documentElement.append(host);
    document.documentElement.style.overflow = "hidden";
    return true;
  };
  const connect = () => {
    const port = browser.runtime.connectNative("wolfreader");
    port.onMessage.addListener((message) => {
      if (message.type === "text") port.postMessage({ text: document.body.innerText.slice(0, 10000) });
      else if (host) close();
      else if (!open()) port.postMessage({ failed: true });
    });
  };
  connect();
  window.addEventListener("pageshow", (e) => { if (e.persisted) connect(); });
})();
