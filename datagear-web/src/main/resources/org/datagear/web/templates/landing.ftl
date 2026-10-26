<#--
 *
 * Copyright 2018-present datagear.tech
 *
 * This file is part of DataGear.
 *
 * DataGear is free software: you can redistribute it and/or modify it under the terms of
 * the GNU Lesser General Public License as published by the Free Software Foundation,
 * either version 3 of the License, or (at your option) any later version.
 *
 * DataGear is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with DataGear.
 * If not, see <https://www.gnu.org/licenses/>.
 *
-->
<#include "include/page_import.ftl">
<#include "include/html_doctype.ftl">
<html lang="zh-CN">
<head>
<meta charset="utf-8" />
<meta name="description" content="DataGear 是开源免费的数据可视化分析平台，连接 SQL、CSV、Excel、HTTP、JSON 等数据源，自由制作图表与看板。" />
<meta name="viewport" content="width=device-width,initial-scale=1.0" />
<meta name="theme-color" content="#000000" />
<link href="${contextPath}/favicon.ico" type="images/x-icon" rel="shortcut icon" />
<link href="${contextPath}/static/css/landing.css?v=${clientCacheCode}" type="text/css" rel="stylesheet" />
<title>DataGear - <@spring.message code='landing.title' /></title>
</head>
<body class="lg">
<div class="lg-vignette" aria-hidden="true"></div>
<div class="lg-grain" aria-hidden="true"></div>
<div class="lg-cursor" aria-hidden="true"></div>
<div class="lg-progress" aria-hidden="true"><span></span></div>

<header class="lg-nav">
	<a class="lg-brand" href="${contextPath}/">DataGear</a>
	<nav class="lg-nav-links" aria-label="<@spring.message code='landing.nav.label' />">
		<a href="#flow"><@spring.message code='landing.nav.flow' /></a>
		<a href="#ai"><@spring.message code='landing.nav.ai' /></a>
		<a href="#selfhost"><@spring.message code='landing.nav.selfhost' /></a>
	</nav>
	<a class="lg-nav-action" href="${contextPath}/login"><@spring.message code='module.login' /></a>
</header>

<main>
<!-- 首屏：数据海洋，滚动时粒子升起聚成柱状图 -->
<section class="hero" id="hero" aria-labelledby="heroTitle">
	<div class="hero-pin">
		<canvas class="hero-canvas" aria-hidden="true"></canvas>
		<div class="hero-horizon" aria-hidden="true"></div>
		<div class="hero-fade" aria-hidden="true"></div>

		<div class="hero-copy">
			<p class="eyebrow"><@spring.message code='landing.hero.eyebrow' /></p>
			<h1 id="heroTitle"><@spring.message code='landing.hero.title' /></h1>
			<p class="hero-sub"><@spring.message code='landing.hero.sub' /></p>
			<div class="hero-actions">
				<a class="btn btn-primary" href="${contextPath}/login"><@spring.message code='landing.hero.cta.primary' /></a>
				<a class="btn btn-ghost" href="#flow"><@spring.message code='landing.hero.cta.secondary' /></a>
			</div>
		</div>

		<div class="hero-verdict" aria-hidden="true">
			<p class="hero-verdict-title"><@spring.message code='landing.hero.morph.title' /></p>
			<p class="hero-verdict-text"><@spring.message code='landing.hero.morph.text' /></p>
		</div>

		<a class="hero-scroll" href="#flow" aria-label="<@spring.message code='landing.hero.scroll' />">
			<span></span>
		</a>
	</div>
</section>

<!-- 从数据到看板：左侧步骤，右侧吸附的真实界面 -->
<section class="flow" id="flow" aria-labelledby="flowTitle">
	<div class="flow-head">
		<p class="eyebrow"><@spring.message code='landing.flow.eyebrow' /></p>
		<h2 id="flowTitle"><@spring.message code='landing.flow.title' /></h2>
		<p class="lede"><@spring.message code='landing.flow.sub' /></p>
	</div>

	<div class="flow-body">
		<ol class="flow-list">
			<li class="flow-step">
				<span class="flow-index">01</span>
				<h3 class="flow-word"><@spring.message code='landing.flow.1.word' /></h3>
				<p class="flow-text"><@spring.message code='landing.flow.1.text' /></p>
				<figure class="flow-thumb">
					<img src="${contextPath}/static/image/landing/connect.png" alt="<@spring.message code='landing.flow.1.alt' />" loading="lazy" />
				</figure>
			</li>
			<li class="flow-step">
				<span class="flow-index">02</span>
				<h3 class="flow-word"><@spring.message code='landing.flow.2.word' /></h3>
				<p class="flow-text"><@spring.message code='landing.flow.2.text' /></p>
				<figure class="flow-thumb">
					<img src="${contextPath}/static/image/landing/query.png" alt="<@spring.message code='landing.flow.2.alt' />" loading="lazy" />
				</figure>
			</li>
			<li class="flow-step">
				<span class="flow-index">03</span>
				<h3 class="flow-word"><@spring.message code='landing.flow.3.word' /></h3>
				<p class="flow-text"><@spring.message code='landing.flow.3.text' /></p>
				<figure class="flow-thumb">
					<img src="${contextPath}/static/image/landing/charts.png" alt="<@spring.message code='landing.flow.3.alt' />" loading="lazy" />
				</figure>
			</li>
			<li class="flow-step">
				<span class="flow-index">04</span>
				<h3 class="flow-word"><@spring.message code='landing.flow.4.word' /></h3>
				<p class="flow-text"><@spring.message code='landing.flow.4.text' /></p>
				<figure class="flow-thumb">
					<img src="${contextPath}/static/image/landing/dashboard.png" alt="<@spring.message code='landing.flow.4.alt' />" loading="lazy" />
				</figure>
			</li>
		</ol>

		<div class="flow-stage" aria-hidden="true">
			<div class="flow-window">
				<div class="flow-window-bar">
					<span class="flow-window-url">datagear / workspace</span>
				</div>
				<div class="flow-screens">
					<img class="flow-screen is-active" src="${contextPath}/static/image/landing/connect.png" alt="" loading="lazy" />
					<img class="flow-screen" src="${contextPath}/static/image/landing/query.png" alt="" loading="lazy" />
					<img class="flow-screen" src="${contextPath}/static/image/landing/charts.png" alt="" loading="lazy" />
					<img class="flow-screen" src="${contextPath}/static/image/landing/dashboard.png" alt="" loading="lazy" />
				</div>
			</div>
		</div>
	</div>
</section>

<!-- AI 生成 -->
<section class="ai" id="ai" aria-labelledby="aiTitle">
	<div class="ai-copy">
		<p class="eyebrow"><@spring.message code='landing.ai.eyebrow' /></p>
		<h2 id="aiTitle"><@spring.message code='landing.ai.title' /></h2>
		<p><@spring.message code='landing.ai.text1' /></p>
		<p><@spring.message code='landing.ai.text2' /></p>
	</div>
	<figure class="ai-demo" aria-label="<@spring.message code='landing.ai.demo.label' />">
		<div class="ai-demo-head">
			<span class="ai-demo-title">datagear · ai</span>
			<span class="ai-demo-badge"><@spring.message code='landing.ai.badge' /></span>
		</div>
		<p class="ai-ask"><@spring.message code='landing.ai.ask' /></p>
		<pre class="ai-sql"><code>SELECT c.NAME AS 客户, SUM(o.AMOUNT) AS 订单总额
FROM orders o
JOIN customers c ON o.CUSTOMER_ID = c.ID
GROUP BY c.NAME
ORDER BY 订单总额 DESC;</code></pre>
		<figcaption><@spring.message code='landing.ai.caption' /></figcaption>
	</figure>
</section>

<!-- 私有部署 -->
<section class="selfhost" id="selfhost" aria-labelledby="selfhostTitle">
	<p class="eyebrow"><@spring.message code='landing.selfhost.eyebrow' /></p>
	<h2 id="selfhostTitle"><@spring.message code='landing.selfhost.title' /></h2>
	<div class="selfhost-grid">
		<div class="selfhost-intro">
			<p class="selfhost-lead"><@spring.message code='landing.selfhost.lead' /></p>
			<p class="selfhost-note"><@spring.message code='landing.selfhost.lead2' /></p>
		</div>
		<ul class="selfhost-points">
			<li><@spring.message code='landing.selfhost.point1' /></li>
			<li><@spring.message code='landing.selfhost.point2' /></li>
			<li><@spring.message code='landing.selfhost.point3' /></li>
		</ul>
	</div>
</section>

<!-- 结尾 -->
<section class="cta" aria-labelledby="ctaTitle">
	<div class="cta-glow" aria-hidden="true"></div>
	<h2 id="ctaTitle"><@spring.message code='landing.cta.title' /></h2>
	<p><@spring.message code='landing.cta.text' /></p>
	<a class="btn btn-primary" href="${contextPath}/login"><@spring.message code='landing.cta.button' /></a>
</section>
</main>

<footer class="lg-footer">
	<div class="lg-footer-brand" aria-hidden="true">DataGear</div>
	<div class="lg-footer-meta">
		<span><@spring.message code='landing.footer.desc' /></span>
		<span>Copyright 2018-2026 datagear.tech</span>
	</div>
</footer>

<script>
(function()
{
	var reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
	var finePointer = window.matchMedia && window.matchMedia('(pointer: fine)').matches;

	function clamp(v, min, max){ return v < min ? min : (v > max ? max : v); }
	function lerp(a, b, t){ return a + (b - a) * t; }
	function easeInOut(t){ return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2; }
	function smoothstep(a, b, v){ return clamp((v - a) / (b - a), 0, 1); }

	/* ---------- 数据海洋 ---------- */

	var canvas = document.querySelector('.hero-canvas');
	var hero = document.querySelector('.hero');
	var pin = document.querySelector('.hero-pin');
	var copy = document.querySelector('.hero-copy');
	var verdict = document.querySelector('.hero-verdict');
	var scrollCue = document.querySelector('.hero-scroll');
	var ocean = null;

	function createOcean(cv)
	{
		var ctx = cv.getContext('2d', { alpha: true });
		var W = 0, H = 0, dpr = 1;
		var points = [];
		var BAR_COUNT = 15;
		var barValues = [];
		var palette = [];
		var start = performance.now();
		var mouse = { x: -9999, y: -9999, on: false };
		var morph = 0;
		var running = false;
		var raf = 0;
		var time = 0;

		for(var p=0; p<24; p++)
		{
			var t = p / 23;
			var r, g, b;
			if(t < 0.45)
			{
				var k = t / 0.45;
				r = Math.round(lerp(8, 18, k));
				g = Math.round(lerp(28, 99, k));
				b = Math.round(lerp(56, 184, k));
			}
			else if(t < 0.80)
			{
				var k1 = (t - 0.45) / 0.35;
				r = Math.round(lerp(18, 41, k1));
				g = Math.round(lerp(99, 151, k1));
				b = Math.round(lerp(184, 255, k1));
			}
			else
			{
				var k2 = (t - 0.80) / 0.20;
				r = Math.round(lerp(41, 170, k2));
				g = Math.round(lerp(151, 240, k2));
				b = Math.round(255);
			}
			palette.push('rgb(' + r + ',' + g + ',' + b + ')');
		}

		for(var bIdx=0; bIdx<BAR_COUNT; bIdx++)
		{
			var v = 0.34 + 0.42 * Math.abs(Math.sin(bIdx * 1.37 + 0.6)) + 0.18 * Math.abs(Math.cos(bIdx * 0.71));
			barValues.push(clamp(v, 0.22, 1));
		}

		function build()
		{
			var rect = cv.getBoundingClientRect();
			W = Math.max(1, rect.width);
			H = Math.max(1, rect.height);
			dpr = Math.min(window.devicePixelRatio || 1, 2);
			cv.width = Math.round(W * dpr);
			cv.height = Math.round(H * dpr);
			ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

			var cols, rows;
			if(W < 560){ cols = 84; rows = 44; }
			else if(W < 960){ cols = 110; rows = 56; }
			else { cols = 152; rows = 78; }

			points.length = 0;

			for(var r=0; r<rows; r++)
			{
				for(var c=0; c<cols; c++)
				{
					var gx = cols > 1 ? c / (cols - 1) : 0;
					var gz = rows > 1 ? r / (rows - 1) : 0;

					// 每个点预先分配柱状图目标位置，滚动时插值过去
					var bi = Math.min(BAR_COUNT - 1, Math.floor(gx * BAR_COUNT));
					var inBar = (gx * BAR_COUNT) - bi;
					var stack = 1 - gz;

					points.push({
						gx: gx,
						gz: gz,
						rand: Math.random(),
						bi: bi,
						inBar: inBar,
						stack: stack,
						// 柱内横向抖动，让柱子看起来是粒子堆成的
						barOffX: (inBar - 0.5) * (0.92 + Math.random() * 0.12),
						barOffZ: (Math.random() - 0.5) * 0.055,
						barH: barValues[bi]
					});
				}
			}
		}

		var horizonRatio = 0.56;

		// 横向不做完全透视收缩，否则远排会全部塌到消失点，看起来像金字塔而不是海面
		function screenX(gx, depth)
		{
			return W * 0.5 + (gx - 0.5) * W * (1.0 + 0.9 * depth);
		}

		function screenY(gz, depth)
		{
			var horizon = H * horizonRatio;
			return horizon + (H * 1.02 - horizon) * depth;
		}

		// depth: 1 最近，0 地平线
		function depthOf(gz)
		{
			return Math.pow(1 - gz, 2.1);
		}

		function draw(now)
		{
			var t = (now - start) / 1000;
			ctx.clearRect(0, 0, W, H);

			var horizon = H * horizonRatio;
			var m = easeInOut(morph);

			ctx.globalCompositeOperation = 'lighter';

			var lastStyle = '';
			var pointSize = H > 720 ? 2.0 : 1.5;

			for(var i=0; i<points.length; i++)
			{
				var pt = points[i];
				var depth = depthOf(pt.gz);

				// 海面波高：四组不同波长叠加，形成大涌与小浪
				var wa = pt.gx * 6.2832;
				var wb = pt.gz * 6.2832;
				var h = 0.60 * Math.sin(wa * 3.0 + t * 0.62)
					  + 0.32 * Math.sin(wb * 2.0 - t * 0.85 + wa * 0.8)
					  + 0.20 * Math.sin((wa + wb) * 2.0 + t * 1.10)
					  + 0.12 * Math.sin(wa * 5.0 - wb * 3.0 - t * 1.70);

				var sx = screenX(pt.gx, depth);
				var sy = screenY(pt.gz, depth) - h * depth * H * 0.115;

				// 鼠标涟漪
				if(mouse.on)
				{
					var dx = sx - mouse.x;
					var dy = sy - mouse.y;
					var d2 = dx * dx + dy * dy;
					var radius = 190;

					if(d2 < radius * radius)
					{
						var d = Math.sqrt(d2) / radius;
						var ripple = Math.sin(d * 9 - t * 4.2) * (1 - d) * (1 - d);
						sy -= ripple * H * 0.028 * depth;
						sx += ripple * 6 * (dx > 0 ? 1 : -1);
					}
				}

				// 柱状图目标位置
				if(m > 0.0001)
				{
					var barGx = (pt.bi + 0.5) / BAR_COUNT;
					var barDepth = 0.76;
					var bx = W * 0.5 + ((barGx - 0.5) + pt.barOffX * 0.055) * W * 0.86;
					var baseY = screenY(barDepth + pt.barOffZ, barDepth * 0.9);
					var barTop = H * 0.40 * pt.barH;
					var by = baseY - pt.stack * barTop;

					// 飞行途中拱起，避免直线穿模
					var arc = Math.sin(Math.PI * m) * H * 0.06 * (0.4 + pt.rand);

					sx = lerp(sx, bx, m);
					sy = lerp(sy, by, m) + arc * (1 - pt.rand * 0.4);
				}

				var hNorm = clamp((h + 1.24) / 2.48, 0, 1);

				// 聚成柱子后，亮度改由柱内高度决定，柱顶最亮
				if(m > 0.001)
					hNorm = lerp(hNorm, 0.28 + pt.stack * 0.72, m);

				var near = Math.pow(1 - pt.gz, 1.5);
				var palIdx = Math.round(clamp(hNorm * 0.72 + near * 0.28, 0, 1) * 23);
				var style = palette[palIdx];
				var size = (pointSize + (palIdx > 18 ? 0.9 : 0)) * (0.45 + depth * 1.0);

				if(style !== lastStyle)
				{
					ctx.fillStyle = style;
					lastStyle = style;
				}

				var alpha = clamp(0.16 + Math.pow(depth, 0.75) * 0.84, 0, 1);

				// 波峰额外扩一圈淡光，近似辉光，避免逐点 shadowBlur 的开销
				if(palIdx > 18)
				{
					ctx.globalAlpha = alpha * 0.20;
					ctx.fillRect(sx - size, sy - size, size * 3, size * 3);
				}

				ctx.globalAlpha = alpha;
				ctx.fillRect(sx, sy, size, size);
			}

			ctx.globalAlpha = 1;
			ctx.globalCompositeOperation = 'source-over';

			if(running)
				raf = requestAnimationFrame(draw);
		}

		function drawStatic()
		{
			morph = 0;
			draw(performance.now());
		}

		return {
			build: build,
			setMorph: function(v){ morph = v; },
			start: function()
			{
				if(running || reduceMotion)
					return;
				running = true;
				raf = requestAnimationFrame(draw);
			},
			stop: function()
			{
				running = false;
				if(raf)
					cancelAnimationFrame(raf);
			},
			isRunning: function(){ return running; },
			setMouse: function(x, y){ mouse.x = x; mouse.y = y; mouse.on = x > -9000; },
			clearMouse: function(){ mouse.on = false; },
			staticFrame: drawStatic
		};
	}

	if(canvas)
	{
		ocean = createOcean(canvas);

		if(reduceMotion)
		{
			ocean.build();
			ocean.staticFrame();
		}
		else
		{
			ocean.build();
			ocean.start();
		}
	}

	/* ---------- 滚动 ---------- */

	var nav = document.querySelector('.lg-nav');
	var progress = document.querySelector('.lg-progress span');
	var glow = document.querySelector('.lg-cursor');
	var heroHeight = 0;
	var pinHeight = 0;

	function measure()
	{
		if(!hero)
			return;
		heroHeight = hero.offsetHeight;
		pinHeight = pin ? pin.offsetHeight : window.innerHeight;
	}

	function onScroll()
	{
		var y = window.scrollY || document.documentElement.scrollTop;
		var max = document.documentElement.scrollHeight - window.innerHeight;
		var ratio = max > 0 ? clamp(y / max, 0, 1) : 0;

		if(progress)
			progress.style.transform = 'scaleX(' + ratio + ')';

		if(nav)
			nav.classList.toggle('is-stuck', y > 24);

		if(!hero || !ocean)
			return;

		var span = Math.max(1, heroHeight - pinHeight);
		var top = hero.offsetTop;
		var p = clamp((y - top) / span, 0, 1);

		if(!reduceMotion)
			ocean.setMorph(smoothstep(0.18, 0.92, p));

		if(copy)
		{
			var fade = 1 - smoothstep(0.02, 0.34, p);
			copy.style.opacity = fade;
			copy.style.transform = 'translate3d(0,' + (-52 * p) + 'px,0)';
			copy.style.pointerEvents = fade < 0.4 ? 'none' : '';
		}

		if(verdict)
		{
			var v = smoothstep(0.62, 0.88, p);
			verdict.style.opacity = v;
			verdict.style.transform = 'translate3d(0,' + (26 * (1 - v)) + 'px,0)';
		}

		if(scrollCue)
			scrollCue.style.opacity = 1 - smoothstep(0.0, 0.12, p);

		syncStep();
	}

	window.addEventListener('scroll', onScroll, { passive: true });
	window.addEventListener('resize', function()
	{
		measure();
		if(ocean)
		{
			ocean.build();
			if(reduceMotion)
				ocean.staticFrame();
		}
		onScroll();
	}, { passive: true });

	measure();

	/* ---------- 指针 ---------- */

	if(!reduceMotion && finePointer)
	{
		var glowX = 0, glowY = 0, curX = 0, curY = 0;

		document.addEventListener('pointermove', function(e)
		{
			glowX = e.clientX;
			glowY = e.clientY;

			if(glow)
				glow.style.opacity = '1';

			if(ocean && canvas)
			{
				var r = canvas.getBoundingClientRect();
				ocean.setMouse(e.clientX - r.left, e.clientY - r.top);
			}
		});

		document.addEventListener('pointerleave', function()
		{
			if(glow)
				glow.style.opacity = '0';
			if(ocean)
				ocean.clearMouse();
		});

		(function follow()
		{
			curX += (glowX - curX) * 0.09;
			curY += (glowY - curY) * 0.09;

			if(glow)
				glow.style.transform = 'translate3d(' + curX + 'px,' + curY + 'px,0)';

			requestAnimationFrame(follow);
		})();
	}

	// 主按钮磁吸
	var magnet = document.querySelector('.btn-primary');

	if(!reduceMotion && magnet && finePointer)
	{
		magnet.addEventListener('pointermove', function(e)
		{
			var r = magnet.getBoundingClientRect();
			var dx = e.clientX - (r.left + r.width / 2);
			var dy = e.clientY - (r.top + r.height / 2);
			magnet.style.transform = 'translate(' + (dx * 0.12) + 'px,' + (dy * 0.18) + 'px)';
		});

		magnet.addEventListener('pointerleave', function()
		{
			magnet.style.transform = '';
		});
	}

	/* ---------- 只对可见区域跑动画 ---------- */

	if(ocean && 'IntersectionObserver' in window)
	{
		new IntersectionObserver(function(entries)
		{
			if(reduceMotion)
				return;
			if(entries[0].isIntersecting)
				ocean.start();
			else
				ocean.stop();
		}, { threshold: 0 }).observe(hero);
	}

	/* ---------- 步骤与截图联动 ---------- */

	var steps = document.querySelectorAll('.flow-step');
	var screens = document.querySelectorAll('.flow-screen');

	function activateStep(index)
	{
		for(var i=0; i<screens.length; i++)
			screens[i].classList.toggle('is-active', i === index);

		for(var j=0; j<steps.length; j++)
			steps[j].classList.toggle('is-current', j === index);
	}

	var activeStep = -1;

	// 取视口中线之上最后一个步骤，随滚动切换右侧截图
	function syncStep()
	{
		if(!steps.length)
			return;

		var scrollTop = window.scrollY || document.documentElement.scrollTop;
		var center = scrollTop + window.innerHeight * 0.5;
		var index = 0;

		for(var i=0; i<steps.length; i++)
		{
			var top = steps[i].getBoundingClientRect().top + scrollTop;

			if(top <= center)
				index = i;
		}

		if(index !== activeStep)
		{
			activeStep = index;
			activateStep(index);
		}
	}

	/* ---------- SQL 流式输出 ---------- */

	var sqlEl = document.querySelector('.ai-sql code');

	if(sqlEl)
	{
		var source = sqlEl.textContent;
		var lines = source.split('\n');

		if(!reduceMotion)
		{
			sqlEl.textContent = '';
			var typed = false;

			var typeAll = function()
			{
				if(typed)
					return;
				typed = true;

				var i = 0;

				(function next()
				{
					if(i >= lines.length)
					{
						sqlEl.classList.add('is-done');
						return;
					}

					var span = document.createElement('span');
					span.className = 'sql-line';
					span.textContent = lines[i] + (i < lines.length - 1 ? '\n' : '');
					sqlEl.appendChild(span);
					i++;
					setTimeout(next, 110);
				})();
			};

			if('IntersectionObserver' in window)
			{
				var sqlObserver = new IntersectionObserver(function(entries)
				{
					if(entries[0].isIntersecting)
					{
						typeAll();
						sqlObserver.disconnect();
					}
				}, { threshold: 0.4 });
				sqlObserver.observe(sqlEl.closest('.ai-demo'));
			}
			else
			{
				typeAll();
			}
		}
	}

	/* ---------- 入场 ---------- */

	// 标题逐字浮现
	var title = document.getElementById('heroTitle');

	if(!reduceMotion && title)
	{
		var text = title.textContent;
		title.textContent = '';

		for(var i=0; i<text.length; i++)
		{
			var span = document.createElement('span');
			span.className = 'split-char';
			span.style.setProperty('--i', i);

			if(text.charAt(i) === ' ')
				span.innerHTML = '&nbsp;';
			else
				span.textContent = text.charAt(i);

			title.appendChild(span);
		}
	}

	if(!reduceMotion && 'IntersectionObserver' in window)
	{
		var targets = document.querySelectorAll('.eyebrow, .flow-head h2, .lede, .flow-step, .ai-copy h2, .ai-copy p, .ai-demo, .selfhost .eyebrow, .selfhost h2, .selfhost-grid, .cta h2, .cta p, .cta .btn');

		for(var t=0; t<targets.length; t++)
			targets[t].classList.add('reveal');

		var observer = new IntersectionObserver(function(entries)
		{
			for(var j=0; j<entries.length; j++)
			{
				if(entries[j].isIntersecting)
				{
					entries[j].target.classList.add('reveal-in');
					observer.unobserve(entries[j].target);
				}
			}
		}, { rootMargin: '0px 0px -12% 0px', threshold: 0.08 });

		for(var k=0; k<targets.length; k++)
			observer.observe(targets[k]);
	}

	onScroll();
})();
</script>
</body>
</html>
