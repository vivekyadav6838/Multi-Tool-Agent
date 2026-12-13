/* --------------------------------------------------
   Hii, I am Vivek — interactions
   -------------------------------------------------- */
(function () {
  "use strict";

  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* ---------- 1. current year in footer ---------- */
  const yearEl = document.getElementById("year");
  if (yearEl) yearEl.textContent = String(new Date().getFullYear());

  /* ---------- 2. typing effect for the subtitle ---------- */
  const typedEl = document.getElementById("typed");
  const phrases = [
    "Nice to meet you.",
    "Welcome to my little corner of the web.",
    "Just a simple hello, made with code.",
    "Have a great day!"
  ];

  function runTyping() {
    if (!typedEl) return;

    if (reduceMotion) {
      typedEl.textContent = phrases[0];
      return;
    }

    let phraseIndex = 0;
    let charIndex = 0;
    let deleting = false;

    function tick() {
      const current = phrases[phraseIndex];

      if (!deleting) {
        charIndex++;
        typedEl.textContent = current.slice(0, charIndex);
        if (charIndex === current.length) {
          deleting = true;
          setTimeout(tick, 1900);
          return;
        }
        setTimeout(tick, 55 + Math.random() * 45);
      } else {
        charIndex--;
        typedEl.textContent = current.slice(0, charIndex);
        if (charIndex === 0) {
          deleting = false;
          phraseIndex = (phraseIndex + 1) % phrases.length;
          setTimeout(tick, 420);
          return;
        }
        setTimeout(tick, 28);
      }
    }

    setTimeout(tick, 700);
  }

  runTyping();

  /* ---------- 3. "Click me" — confetti + message ---------- */
  const surpriseBtn = document.getElementById("surprise");
  const hint = document.getElementById("hint");
  const colors = ["#7c6cff", "#22d3ee", "#ff6bb5", "#ffd166", "#4ade80", "#ffffff"];

  const messages = [
    "You clicked! That made my day. 🎉",
    "Boom! Confetti delivered. ✨",
    "Consider yourself officially greeted. 👋",
    "Nice click. 10 out of 10. 🏆"
  ];

  let clickCount = 0;

  function burstConfetti(amount) {
    if (reduceMotion) return;

    for (let i = 0; i < amount; i++) {
      const piece = document.createElement("span");
      piece.className = "confetti";

      const size = 6 + Math.random() * 8;
      piece.style.width = size + "px";
      piece.style.height = size * (1.2 + Math.random()) + "px";
      piece.style.left = Math.random() * 100 + "vw";
      piece.style.top = -20 - Math.random() * 60 + "px";
      piece.style.background = colors[Math.floor(Math.random() * colors.length)];
      piece.style.setProperty("--dx", (Math.random() * 220 - 110) + "px");
      piece.style.setProperty("--rot", Math.round(Math.random() * 900 - 450) + "deg");
      piece.style.animationDuration = 1.9 + Math.random() * 1.6 + "s";
      piece.style.animationDelay = Math.random() * 0.3 + "s";
      piece.style.opacity = 0.9;

      document.body.appendChild(piece);
      piece.addEventListener("animationend", () => piece.remove());
    }
  }

  if (surpriseBtn) {
    surpriseBtn.addEventListener("click", () => {
      burstConfetti(70);
      clickCount++;

      if (hint) {
        hint.textContent = messages[(clickCount - 1) % messages.length];
      }

      // tiny press feedback for keyboard/touch users
      surpriseBtn.animate(
        [
          { transform: "scale(1)" },
          { transform: "scale(0.94)" },
          { transform: "scale(1)" }
        ],
        { duration: 260, easing: "ease-out" }
      );
    });
  }

  /* ---------- 4. gentle parallax on the background blobs ---------- */
  if (!reduceMotion && window.matchMedia("(pointer: fine)").matches) {
    const blobs = document.querySelectorAll(".blob");
    let rafId = null;

    window.addEventListener("pointermove", (event) => {
      if (rafId) return;
      rafId = requestAnimationFrame(() => {
        const x = (event.clientX / window.innerWidth - 0.5) * 2;
        const y = (event.clientY / window.innerHeight - 0.5) * 2;

        blobs.forEach((blob, i) => {
          const depth = (i + 1) * 9;
          blob.style.translate = `${x * depth}px ${y * depth}px`;
        });

        rafId = null;
      });
    });

    window.addEventListener("pointerleave", () => {
      blobs.forEach((blob) => (blob.style.translate = "0px 0px"));
    });
  }
})();
