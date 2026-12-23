/* بعض النماذج تكتب LaTeX رغم الطلب: نحوّله إلى نص رياضي مقروء بين علامتي ` */
const tidyTex = (() => {
  const SY = {times:'×', cdot:'·', div:'÷', pm:'±', leq:'≤', le:'≤', geq:'≥', ge:'≥', neq:'≠', ne:'≠', approx:'≈', pi:'π', degree:'°', circ:'°', angle:'∠', perp:'⊥', parallel:'∥', rightarrow:'→', to:'→', Rightarrow:'⇒', implies:'⇒', alpha:'α', beta:'β', theta:'θ', Delta:'Δ', Omega:'Ω', rho:'ρ', lambda:'λ', infty:'∞', in:'∈', quad:' ', qquad:' '};
  const wrap = x => /^[\p{L}\d.]+$/u.test(x.trim()) ? x.trim() : `(${x.trim()})`;
  const math = m => {
    for (let i = 0; i < 4; i++) m = m
      .replace(/\\(?:text|mathrm|mathbf|operatorname|vec|overrightarrow|widehat|boxed)\s*\{([^{}]*)\}/g, '$1')
      .replace(/([\^_])\{([^{}]*)\}/g, (_, c, a) => c === '_' ? a : /^\w+$/.test(a) ? '^' + a : `^(${a})`)
      .replace(/\\sqrt\s*\{([^{}]*)\}/g, (_, a) => '√' + wrap(a))
      .replace(/\\[dt]?frac\s*\{([^{}]*)\}\s*\{([^{}]*)\}/g, (_, a, b) => wrap(a) + '/' + wrap(b));
    return m.replace(/\\(?:begin|end)\{\w+\*?\}/g, '').replace(/\\\\/g, ' ; ').replace(/\\(?:left|right|displaystyle)(?![A-Za-z])|\\[,;!:]/g, '')
      .replace(/\\([A-Za-z]+)/g, (_, w) => SY[w] ?? w).replace(/[&{}\\]/g, '').replace(/\^°/g, '°').replace(/\s+/g, ' ').trim();
  };
  const q = s => '`' + math(s) + '`';
  return t => t
    .replace(/\\\[([\s\S]+?)\\\]|\$\$([\s\S]+?)\$\$/g, (_, a, b) => '\n' + q(a ?? b) + '\n')
    .replace(/`?\\\((.+?)\\\)`?/g, (_, a) => q(a))
    .replace(/`?\$(?!\s)([^$\n`]+?)(?<!\s)\$`?/g, (_, a) => q(a))
    .replace(/`([^`\n]*\\[^`\n]*)`/g, (_, a) => q(a))
    .replace(/^\s*(---+|\*\*\*+)\s*$/gm, '');
})();
