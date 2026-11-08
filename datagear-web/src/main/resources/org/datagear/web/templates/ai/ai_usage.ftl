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
<#include "../include/page_import.ftl">
<#include "../include/html_doctype.ftl">
<html>
<head>
<#include "../include/html_head.ftl">
<title>
	<@spring.message code='ai.usage' />
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-manager h-full flex flex-column overflow-auto">
	<div class="page-header flex align-items-center gap-2 p-1 flex-grow-0 flex-wrap">
		<h3 class="m-0"><@spring.message code='ai.usage' /></h3>
		<div class="flex-grow-1"></div>
		<p-button label="<@spring.message code='ai.usage.range7' />"
			:class="{'p-button-outlined': pm.days!=7}" @click="onRange(7)"></p-button>
		<p-button label="<@spring.message code='ai.usage.range30' />"
			:class="{'p-button-outlined': pm.days!=30}" @click="onRange(30)"></p-button>
		<p-button label="<@spring.message code='ai.usage.range90' />"
			:class="{'p-button-outlined': pm.days!=90}" @click="onRange(90)"></p-button>
		<p-button label="<@spring.message code='ai.usage.cleanup' />" class="p-button-warning"
			:loading="pm.cleaning" @click="onCleanup"></p-button>
	</div>
	<div class="page-content flex-grow-1 overflow-auto p-2">
		<div class="flex flex-wrap gap-2 mb-3">
			<div class="metric-card p-2 border-round surface-card border-1 surface-border">
				<div class="metric-title"><@spring.message code='ai.usage.genTotal' /></div>
				<div class="metric-value">{{pm.report.genTotal}}</div>
			</div>
			<div class="metric-card p-2 border-round surface-card border-1 surface-border">
				<div class="metric-title"><@spring.message code='ai.usage.adoptionRate' /></div>
				<div class="metric-value">{{pm.report.adoptionRate}}%</div>
			</div>
			<div class="metric-card p-2 border-round surface-card border-1 surface-border">
				<div class="metric-title"><@spring.message code='ai.usage.correctionRate' /></div>
				<div class="metric-value">{{pm.report.correctionRate}}%</div>
				<div class="text-sm text-color-secondary">{{pm.report.corrected}} / {{pm.report.adopted}}</div>
			</div>
			<div class="metric-card p-2 border-round surface-card border-1 surface-border">
				<div class="metric-title"><@spring.message code='ai.usage.failureRate' /></div>
				<div class="metric-value">{{pm.report.failureRate}}%</div>
			</div>
			<div class="metric-card p-2 border-round surface-card border-1 surface-border">
				<div class="metric-title"><@spring.message code='ai.usage.avgCost' /></div>
				<div class="metric-value">{{pm.report.avgCostMs}} ms</div>
			</div>
			<div class="metric-card p-2 border-round surface-card border-1 surface-border">
				<div class="metric-title"><@spring.message code='ai.usage.tokenTotal' /></div>
				<div class="metric-value">{{pm.report.tokenTotal}}</div>
			</div>
			<div class="metric-card p-2 border-round surface-card border-1 surface-border">
				<div class="metric-title"><@spring.message code='ai.usage.chatCount' /></div>
				<div class="metric-value">{{pm.report.chatCount}}</div>
			</div>
		</div>

		<div class="border-round surface-card border-1 surface-border p-2 mb-3">
			<div class="font-bold mb-2"><@spring.message code='ai.usage.trend' /></div>
			<div class="flex align-items-end gap-1" style="height:140px;">
				<div v-for="(item, index) in pm.report.trend" :key="index"
					class="flex flex-column align-items-center justify-content-end flex-grow-1"
					:title="item.date + ' 生成' + item.gen + ' / 工作台' + item.chat + ' / token' + item.tokens">
					<div class="trend-bar"
						:style="{height: trendHeight(item.gen) + 'px', width: '70%'}"></div>
				</div>
			</div>
			<div class="flex justify-content-between text-sm text-color-secondary mt-1"
				v-if="pm.report.trend.length > 0">
				<span>{{pm.report.trend[0].date}}</span>
				<span>{{pm.report.trend[pm.report.trend.length-1].date}}</span>
			</div>
		</div>

		<div class="grid">
			<div class="col-12 md:col-6" v-for="rank in pm.ranks" :key="rank.key">
				<div class="border-round surface-card border-1 surface-border p-2 mb-3">
					<div class="font-bold mb-2">{{rank.title}}</div>
					<table class="w-full text-sm" style="border-collapse:collapse;">
						<tr v-for="(item, index) in pm.report[rank.key]" :key="index">
							<td class="p-1 border-bottom-1 surface-border" style="width:60%;">{{rank.label(item)}}</td>
							<td class="p-1 border-bottom-1 surface-border text-right">{{item.count}}</td>
						</tr>
						<tr v-if="pm.report[rank.key].length == 0">
							<td class="p-1 text-color-secondary" colspan="2"><@spring.message code='ai.usage.noData' /></td>
						</tr>
					</table>
				</div>
			</div>
		</div>

		<div class="border-round surface-card border-1 surface-border p-2">
			<div class="font-bold mb-2"><@spring.message code='ai.usage.tableStats' /></div>
			<table class="w-full text-sm" style="border-collapse:collapse;">
				<tr class="surface-100">
					<th class="p-1 text-left"><@spring.message code='ai.usage.tableName' /></th>
					<th class="p-1 text-right"><@spring.message code='ai.usage.rowCount' /></th>
				</tr>
				<tr v-for="(item, index) in pm.tableStats" :key="index">
					<td class="p-1 border-bottom-1 surface-border">{{item.name}}</td>
					<td class="p-1 border-bottom-1 surface-border text-right">{{item.rowCount}}</td>
				</tr>
			</table>
		</div>
	</div>
</div>
<style>
.metric-card{min-width:150px;}
.metric-title{color:#6b7280;font-size:0.85rem;}
.metric-value{font-size:1.5rem;font-weight:bold;}
.trend-bar{background:#4f8cff;border-radius:2px 2px 0 0;min-height:1px;}
</style>
<script>
(function(po)
{
	po.vuePageModel(
	{
		days: 7,
		report: { trend: [], providers: [], schemas: [], tables: [], failures: [], quotaRanks: [] },
		tableStats: [],
		cleaning: false,
		ranks:
		[
			{ key: "providers", title: "<@spring.message code='ai.usage.providers' />", label: function(item){ return item.providerId; } },
			{ key: "schemas", title: "<@spring.message code='ai.usage.schemas' />", label: function(item){ return item.schemaId; } },
			{ key: "tables", title: "<@spring.message code='ai.usage.tables' />", label: function(item){ return item.table; } },
			{ key: "failures", title: "<@spring.message code='ai.usage.failures' />", label: function(item){ return item.reason; } },
			{ key: "quotaRanks", title: "<@spring.message code='ai.usage.quotaRanks' />", label: function(item){ return item.userId; } }
		]
	});

	po.vueMethod(
	{
		trendHeight: function(value)
		{
			var max = 0;

			for(var i=0; i<po.vuePageModel().report.trend.length; i++)
				max = Math.max(max, po.vuePageModel().report.trend[i].gen);

			if(max <= 0 || !value)
				return 1;

			return Math.max(1, Math.round(value * 130 / max));
		},

		onRange: function(days)
		{
			po.vuePageModel().days = days;
			po.loadReport();
		},

		onCleanup: function()
		{
			var pm = po.vuePageModel();

			if(!window.confirm("<@spring.message code='ai.usage.confirmCleanup' />"))
				return;

			pm.cleaning = true;

			po.ajax("/ai/usage/cleanup",
			{
				type: "POST",
				dataType: "json",
				data: {},
				success: function()
				{
					$.tipSuccess("<@spring.message code='ai.usage.cleanupDone' />");
					po.loadReport();
					po.loadTableStats();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.usage.cleanupFailed' />");
				},
				complete: function()
				{
					pm.cleaning = false;
				}
			});
		}
	});

	po.loadReport = function()
	{
		var pm = po.vuePageModel();

		po.getJson("/ai/usage/report", { days: pm.days }, function(report)
		{
			pm.report = report;
		});
	};

	po.loadTableStats = function()
	{
		var pm = po.vuePageModel();

		po.getJson("/ai/usage/tableStats", {}, function(stats)
		{
			pm.tableStats = stats;
		});
	};

	po.vueMounted(function()
	{
		po.loadReport();
		po.loadTableStats();
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl" />
</body>
</html>
