/*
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
 */

package org.datagear.web.template;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/**
 * 页面模板静态检查。
 * <p>
 * 这类问题不会被后端单元测试发现，只会在浏览器里表现为整页空白或控件不显示：
 * </p>
 * <ul>
 * <li>模板里的 {@code p-xxx} 组件在打包好的 PrimeVue 资源里不存在（组件名随版本改名后遗留）</li>
 * <li>独立页面使用了 Vue 页面模型，却既没引入 {@code page_vue_mount.ftl} 也没调用 {@code vueMount()}，导致从未挂载</li>
 * <li>页面脚本结尾把 {@code (${pid})} 误写成 {@code (po)}，页面脚本执行即报 ReferenceError</li>
 * </ul>
 *
 * @author datagear@163.com
 */
public class TemplateAssetScanTest
{
	private static final File TEMPLATES_DIR = new File("src/main/resources/org/datagear/web/templates");

	private static final File LIB_DIR = new File("src/main/resources/org/datagear/web/static/lib");

	private static final Pattern COMPONENT_TAG_PATTERN = Pattern.compile("<(p-[a-z0-9]+(?:-[a-z0-9]+)*)");

	private static final Pattern COMPONENT_NAME_PATTERN = Pattern.compile("name:\"([A-Za-z0-9]+)\"");

	private static final Pattern WRONG_SCRIPT_BINDING_PATTERN = Pattern.compile("^\\(po\\);\\s*$", Pattern.MULTILINE);

	private static final Pattern MESSAGE_CODE_PATTERN = Pattern.compile(
			"@spring\\.message\\s+code='([^']+)'");

	/**
	 * AI 页面引用的 i18n 消息码必须在资源文件中存在。
	 * <p>
	 * 缺失时 FreeMarker 会抛异常并中断整页渲染，浏览器表现为页面空白或只渲染出一半。
	 * </p>
	 *
	 * @throws IOException
	 */
	@Test
	public void aiTemplateMessageCodesMustExist() throws IOException
	{
		File aiDir = new File(TEMPLATES_DIR, "ai");
		File messageFile = new File(TEMPLATES_DIR.getParentFile(), "i18n/message.properties");

		if (!messageFile.exists())
			fail("未找到消息资源文件：" + messageFile.getAbsolutePath());

		java.util.Properties properties = new java.util.Properties();

		try (java.io.Reader reader = new java.io.InputStreamReader(Files.newInputStream(messageFile.toPath()),
				StandardCharsets.UTF_8))
		{
			properties.load(reader);
		}

		StringBuilder violations = new StringBuilder();
		File[] files = aiDir.listFiles((dir, name) -> name.endsWith(".ftl"));

		if (files == null)
			fail("未找到 AI 模板目录：" + aiDir.getAbsolutePath());

		Set<String> checked = new LinkedHashSet<String>();

		for (File file : files)
		{
			Matcher matcher = MESSAGE_CODE_PATTERN.matcher(read(file));

			while (matcher.find())
			{
				String code = matcher.group(1);

				if (checked.add(code) && !properties.containsKey(code))
					violations.append("\n  ").append(code).append("  <- ").append(file.getName());
			}
		}

		if (violations.length() > 0)
			fail("AI 模板引用了不存在的 i18n 消息码：" + violations);
	}

	@Test
	public void pComponentsMustExistInPackedPrimeVue() throws IOException
	{
		Set<String> packedNames = readPackedComponentNames();
		Map<String, Set<String>> usages = new LinkedHashMap<String, Set<String>>();

		for (File file : listTemplates())
		{
			String content = read(file);

			Matcher matcher = COMPONENT_TAG_PATTERN.matcher(content);

			while (matcher.find())
				usages.computeIfAbsent(matcher.group(1), k -> new LinkedHashSet<String>())
						.add(relative(file));
		}

		StringBuilder violations = new StringBuilder();

		for (Map.Entry<String, Set<String>> entry : usages.entrySet())
		{
			String flattened = entry.getKey().substring("p-".length()).replace("-", "");

			if (!packedNames.contains(flattened.toLowerCase()))
			{
				for (String usage : entry.getValue())
					violations.append("\n  ").append(entry.getKey()).append("  <- ").append(usage);
			}
		}

		if (violations.length() > 0)
			fail("模板使用了打包资源中不存在的 PrimeVue 组件：" + violations);

		assertTrue(usages.size() > 0);
	}

	@Test
	public void vuePagesMustMountAndBindPageObject() throws IOException
	{
		StringBuilder violations = new StringBuilder();

		for (File file : listTemplates())
		{
			String content = read(file);

			// 片段模板没有独立的 html 骨架，由引用它的页面负责挂载
			if (!content.contains("</html>"))
				continue;

			if (!content.contains("vuePageModel("))
				continue;

			// 页面模型可能在异步回调里才建好，这类页面会在回调内自行调用 po.vueMount()
			boolean included = content.contains("page_vue_mount.ftl");
			boolean selfMounted = content.contains("vueMount(");

			if (!included && !selfMounted)
				violations.append("\n  缺少 page_vue_mount 引入或 vueMount() 调用：").append(relative(file));

			if (WRONG_SCRIPT_BINDING_PATTERN.matcher(content).find())
				violations.append("\n  脚本结尾应写 (${pid})，不能写 (po)：").append(relative(file));
		}

		if (violations.length() > 0)
			fail("页面未能挂载 Vue：" + violations);
	}

	protected Set<String> readPackedComponentNames() throws IOException
	{
		Set<String> names = new LinkedHashSet<String>();

		File[] primeVueDirs = LIB_DIR.listFiles((dir, name) -> name.startsWith("primevue@"));

		if (primeVueDirs == null || primeVueDirs.length < 1)
			fail("未找到打包好的 PrimeVue 资源目录：" + LIB_DIR.getAbsolutePath());

		for (File dir : primeVueDirs)
		{
			File[] bundles = dir.listFiles((d, name) -> name.startsWith("primevue.min.") && name.endsWith(".js"));

			if (bundles == null)
				continue;

			for (File bundle : bundles)
			{
				Matcher matcher = COMPONENT_NAME_PATTERN.matcher(read(bundle));

				while (matcher.find())
					names.add(matcher.group(1).toLowerCase());
			}
		}

		if (names.isEmpty())
			fail("未能从 PrimeVue 打包文件中解析出任何组件名");

		return names;
	}

	protected List<File> listTemplates() throws IOException
	{
		if (!TEMPLATES_DIR.exists())
			fail("未找到模板目录：" + TEMPLATES_DIR.getAbsolutePath());

		List<File> files = new ArrayList<File>();

		Files.walk(TEMPLATES_DIR.toPath()).filter(p -> p.toString().endsWith(".ftl"))
				.forEach(p -> files.add(p.toFile()));

		if (files.isEmpty())
			fail("模板目录下没有任何 .ftl 文件：" + TEMPLATES_DIR.getAbsolutePath());

		return files;
	}

	protected String read(File file) throws IOException
	{
		return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
	}

	protected String relative(File file) throws IOException
	{
		return TEMPLATES_DIR.getCanonicalFile().toPath().relativize(file.getCanonicalFile().toPath()).toString()
				.replace(File.separatorChar, '/');
	}
}
