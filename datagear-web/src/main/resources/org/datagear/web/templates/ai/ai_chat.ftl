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
	<@spring.message code='ai.chat' />
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-chat h-full flex flex-column overflow-hidden">
	<div class="page-header flex align-items-center p-1 flex-grow-0">
		<h3 class="m-0"><@spring.message code='ai.chat' /></h3>
		<div class="flex-grow-1"></div>
		<p-button label="<@spring.message code='ai.chat.newSession' />" @click="onNewSession"></p-button>
	</div>
	<div class="flex flex-grow-1 overflow-hidden" style="min-height:0;">
		<div class="chat-session-list border-right-1 surface-border flex-shrink-0 overflow-auto p-1"
			style="width:240px;">
			<div v-for="session in pm.sessions" :key="session.id"
				class="session-item p-2 mb-1 border-round cursor-pointer flex align-items-center gap-1"
				:class="{'surface-200': pm.selectedSession && pm.selectedSession.id==session.id}"
				@click="onSelectSession(session)">
				<span class="flex-grow-1 white-space-nowrap overflow-hidden text-overflow-ellipsis">
					{{session.title}}
				</span>
				<i class="pi pi-trash text-color-secondary" style="font-size:0.8rem;"
					@click.stop="onDeleteSession(session)"></i>
			</div>
			<div v-if="pm.sessions.length==0" class="text-color-secondary text-sm p-2">
				<@spring.message code='ai.chat.emptySessionList' />
			</div>
		</div>
		<div class="flex-grow-1 flex flex-column overflow-hidden">
			<div class="flex-grow-1 overflow-auto p-2 chat-message-area" ref="messageArea">
				<div v-if="!pm.selectedSession" class="text-color-secondary text-center mt-6">
					<@spring.message code='ai.chat.empty' />
				</div>
				<div v-for="(message, index) in pm.messages" :key="index" class="mb-3">
					<div v-if="message.role=='USER'" class="flex justify-content-end">
						<div class="p-2 border-round surface-200" style="max-width:80%;white-space:pre-wrap;">{{message.content}}</div>
					</div>
					<div v-else class="flex flex-column gap-1" style="max-width:100%;">
						<div v-if="message.error" class="p-inline-message p-inline-message-error flex flex-column">
							<span>{{message.error}}</span>
							<span v-if="suggestError(message.error)" class="text-sm mt-1">{{suggestError(message.error)}}</span>
						</div>
						<div v-if="message.content" class="chat-answer" v-html="renderMarkdown(message.content)"></div>
						<div v-if="message.sql" class="chat-sql">
							<div class="flex align-items-center gap-2 mb-1">
								<strong>SQL</strong>
								<template v-if="!message.editing">
									<p-button type="button" label="<@spring.message code='ai.chat.copySql' />"
										class="p-button-sm p-button-text" @click="onCopySql(message)"></p-button>
									<p-button type="button" label="<@spring.message code='ai.chat.editSql' />"
										class="p-button-sm p-button-text" @click="onEditSql(message)"></p-button>
								</template>
								<template v-else>
									<p-button type="button" label="<@spring.message code='ai.chat.runSql' />"
										class="p-button-sm p-button-text" :loading="message.running"
										@click="onRunSql(message)"></p-button>
									<p-button type="button" label="<@spring.message code='cancel' />"
										class="p-button-sm p-button-text" @click="onCancelEditSql(message)"></p-button>
								</template>
							</div>
							<p-textarea v-if="message.editing" v-model="message.sqlDraft" rows="6"
								class="w-full font-monospace text-sm"></p-textarea>
							<pre v-else class="surface-ground p-2 border-round overflow-auto m-0">{{message.sql}}</pre>
						</div>
						<div v-if="hasLineage(message.lineage)" class="chat-lineage text-sm surface-50 border-1 surface-border border-round p-2">
							<div class="font-bold mb-1"><@spring.message code='ai.chat.lineage' /></div>
							<div v-if="message.lineage.tables && message.lineage.tables.length">
								<span class="text-color-secondary"><@spring.message code='ai.chat.lineageTables' />：</span>
								{{message.lineage.tables.join("、")}}
							</div>
							<div v-if="message.lineage.timeConditions && message.lineage.timeConditions.length">
								<span class="text-color-secondary"><@spring.message code='ai.chat.lineageTime' />：</span>
								{{message.lineage.timeConditions.join("；")}}
							</div>
							<div v-if="message.lineage.filters && message.lineage.filters.length">
								<span class="text-color-secondary"><@spring.message code='ai.chat.lineageFilters' />：</span>
								{{message.lineage.filters.join("；")}}
							</div>
							<div v-if="message.lineage.groupBy && message.lineage.groupBy.length">
								<span class="text-color-secondary"><@spring.message code='ai.chat.lineageGroup' />：</span>
								{{message.lineage.groupBy.join("、")}}
							</div>
							<div v-if="message.lineage.orderBy && message.lineage.orderBy.length">
								<span class="text-color-secondary"><@spring.message code='ai.chat.lineageOrder' />：</span>
								{{message.lineage.orderBy.join("、")}}
							</div>
							<div v-if="message.lineage.limit">
								<span class="text-color-secondary"><@spring.message code='ai.chat.lineageLimit' />：</span>
								{{message.lineage.limit}}
							</div>
							<div class="text-color-secondary mt-1"><@spring.message code='ai.chat.lineageHint' /></div>
						</div>
						<div v-if="message.result" class="chat-result">
							<div class="text-sm text-color-secondary mb-1">
								<@spring.message code='ai.chat.resultSummary' />：{{message.result.rowCount}}
								<#-- 行 -->
								<span v-if="message.result.truncated">
									（<@spring.message code='ai.chat.truncated' />）
								</span>
							</div>
							<div class="overflow-auto border-1 surface-border border-round" style="max-height:320px;">
								<table class="w-full text-sm" style="border-collapse:collapse;">
									<thead>
										<tr class="surface-100">
											<th v-for="(column, ci) in message.result.columns" :key="ci"
												class="p-1 text-left border-bottom-1 surface-border white-space-nowrap">
												{{column}}
											</th>
										</tr>
									</thead>
									<tbody>
										<tr v-for="(row, ri) in renderRows(message.result)" :key="ri">
											<td v-for="(value, ci) in row" :key="ci"
												class="p-1 border-bottom-1 surface-border">{{value}}</td>
										</tr>
									</tbody>
								</table>
							</div>
						</div>
						<div v-if="message.chart" class="text-sm">
							<i class="pi pi-chart-bar mr-1"></i>
							<@spring.message code='ai.chat.chartSuggestion' />：{{message.chart.title}}
							（{{message.chart.pluginId}}）
						</div>
						<div v-if="message.role=='ASSISTANT' && message.sql" class="flex gap-1 flex-wrap">
							<p-button type="button" label="<@spring.message code='ai.chat.saveReport' />"
								class="p-button-sm p-button-text" :disabled="!message.content"
								@click="onSaveReport(message)"></p-button>
							<p-button type="button" label="<@spring.message code='ai.chat.saveDataSet' />"
								class="p-button-sm p-button-text" @click="onSaveDataSet(message)"></p-button>
							<p-button type="button" label="<@spring.message code='ai.chat.saveDashboard' />"
								class="p-button-sm p-button-text" :disabled="!message.chart"
								@click="onSaveDashboard(message)"></p-button>
							<p-button type="button" label="<@spring.message code='ai.chat.exportCsv' />"
								class="p-button-sm p-button-text" :disabled="!message.result"
								@click="onExportCsv(message)"></p-button>
						</div>
					</div>
				</div>
				<div v-if="pm.asking" class="text-color-secondary text-sm">
					<i class="pi pi-spin pi-spinner mr-1"></i><@spring.message code='ai.chat.thinking' />
				</div>
			</div>
			<div class="p-2 border-top-1 surface-border flex-grow-0" v-if="pm.selectedSession">
				<div class="flex gap-2 align-items-end">
					<p-textarea v-model="pm.input" rows="2" class="input w-full" :disabled="pm.asking"
						placeholder="<@spring.message code='ai.chat.question.placeholder' />">
					</p-textarea>
					<p-button type="button" label="<@spring.message code='ai.chat.send' />"
						:loading="pm.asking" :disabled="pm.asking" @click="onAsk"></p-button>
				</div>
			</div>
		</div>
	</div>

	<p-dialog :header="<@spring.message code='ai.chat.newSession' />" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'32rem'}"
		v-model:visible="pm.sessionForm.show">
		<div class="page page-form">
			<form class="flex flex-column">
				<div class="page-form-content flex-grow-1 px-2 py-1">
					<div class="field grid">
						<label class="field-label col-12 mb-2">
							<@spring.message code='dataSource' />
						</label>
						<div class="field-input col-12">
							<div class="p-inputgroup">
								<p-inputtext v-model="pm.sessionForm.dtbsSource.title" readonly class="input"></p-inputtext>
								<p-button type="button" label="<@spring.message code='select' />"
									@click="onSelectDtbsSource"></p-button>
							</div>
						</div>
					</div>
					<div class="field grid">
						<label class="field-label col-12 mb-2">
							<@spring.message code='ai.chat.sessionTitle' />
						</label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.sessionForm.title" class="input w-full" maxlength="200">
							</p-inputtext>
						</div>
					</div>
				</div>
				<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
					<p-button type="button" label="<@spring.message code='ai.chat.create' />"
						:loading="pm.sessionForm.saving" @click="onCreateSession"></p-button>
					<p-button type="button" label="<@spring.message code='close' />" class="p-button-secondary"
						@click="pm.sessionForm.show=false"></p-button>
				</div>
			</form>
		</div>
	</p-dialog>

	<p-dialog :header="<@spring.message code='ai.chat.saveReport' />" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'30rem'}"
		v-model:visible="pm.reportForm.show">
		<div class="page page-form">
			<div class="page-form-content px-2 py-1">
				<div class="field grid">
					<label class="field-label col-12 mb-2">
						<@spring.message code='ai.chat.reportTitle' />
					</label>
					<div class="field-input col-12">
						<p-inputtext v-model="pm.reportForm.title" class="input w-full" maxlength="200">
						</p-inputtext>
					</div>
				</div>
			</div>
			<div class="page-form-foot flex justify-content-center gap-2 pt-2">
				<p-button type="button" label="<@spring.message code='save' />"
					:loading="pm.reportForm.saving" @click="onConfirmSaveReport"></p-button>
				<p-button type="button" label="<@spring.message code='close' />" class="p-button-secondary"
					@click="pm.reportForm.show=false"></p-button>
			</div>
		</div>
	</p-dialog>

	<p-dialog :header="<@spring.message code='ai.chat.saveDataSet' />" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'30rem'}"
		v-model:visible="pm.dataSetForm.show">
		<div class="page page-form">
			<div class="page-form-content px-2 py-1">
				<div class="field grid">
					<label class="field-label col-12 mb-2">
						<@spring.message code='ai.chat.dataSetName' />
					</label>
					<div class="field-input col-12">
						<p-inputtext v-model="pm.dataSetForm.name" class="input w-full" maxlength="200">
						</p-inputtext>
					</div>
				</div>
			</div>
			<div class="page-form-foot flex justify-content-center gap-2 pt-2">
				<p-button type="button" label="<@spring.message code='save' />"
					:loading="pm.dataSetForm.saving" @click="onConfirmSaveDataSet"></p-button>
				<p-button type="button" label="<@spring.message code='close' />" class="p-button-secondary"
					@click="pm.dataSetForm.show=false"></p-button>
			</div>
		</div>
	</p-dialog>
</div>
<script>
(function(po)
{
	po.vuePageModel(
	{
		sessions: [],
		selectedSession: null,
		messages: [],
		input: "",
		asking: false,
		sessionForm:
		{
			show: false,
			saving: false,
			dtbsSource: {},
			title: ""
		},
		dataSetForm:
		{
			show: false,
			saving: false,
			name: "",
			message: null
		},
		reportForm:
		{
			show: false,
			saving: false,
			title: "",
			message: null
		}
	});

	po.vueMethod(
	{
		renderMarkdown: function(text)
		{
			if(!text)
				return "";

			if(typeof marked == "undefined")
				return $.escapeHtml(text);

			return marked.parse(text);
		},

		renderRows: function(result)
		{
			if(!result || !result.rows)
				return [];

			return result.rows.slice(0, 100);
		},

		scrollToBottom: function()
		{
			po.scrollToBottom();
		},

		loadSessions: function()
		{
			po.loadSessions();
		},

		onSelectSession: function(session)
		{
			var pm = po.vuePageModel();
			pm.selectedSession = session;
			pm.messages = [];

			po.getJson("/ai/chat/session/messages", { sessionId: session.id }, function(messages)
			{
				var list = [];

				for(var i=0; i<messages.length; i++)
					list.push(po.normalizeMessage(messages[i]));

				pm.messages = list;
			});
		},

		onNewSession: function()
		{
			var pm = po.vuePageModel();
			pm.sessionForm =
			{
				show: true,
				saving: false,
				dtbsSource: {},
				title: ""
			};
		},

		onSelectDtbsSource: function()
		{
			po.openSelect("/dtbsSource/select", function(dtbsSource)
			{
				po.vuePageModel().sessionForm.dtbsSource = dtbsSource;
			});
		},

		onCreateSession: function()
		{
			var pm = po.vuePageModel();
			var form = pm.sessionForm;

			if(!form.dtbsSource.id)
			{
				$.tipWarn("<@spring.message code='ai.sql.selectDataSourceFirst' />");
				return;
			}

			form.saving = true;

			po.ajax("/ai/chat/session/saveAdd",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: form.dtbsSource.id,
					title: form.title
				},
				success: function(data)
				{
					form.show = false;
					po.loadSessions();

					pm.selectedSession =
					{
						id: data.id,
						schemaId: form.dtbsSource.id,
						title: (form.title || "<@spring.message code='ai.chat.defaultTitle' />")
					};
					pm.messages = [];
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.saveFailed' />");
				},
				complete: function()
				{
					form.saving = false;
				}
			});
		},

		onDeleteSession: function(session)
		{
			if(!window.confirm("<@spring.message code='ai.chat.confirmDelete' />"))
				return;

			var pm = po.vuePageModel();

			po.ajax("/ai/chat/session/delete",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { ids: [ session.id ] },
				success: function()
				{
					if(pm.selectedSession && pm.selectedSession.id == session.id)
					{
						pm.selectedSession = null;
						pm.messages = [];
					}

					po.loadSessions();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.deleteFailed' />");
				}
			});
		},

		onAsk: function()
		{
			var pm = po.vuePageModel();

			if(!pm.selectedSession)
			{
				$.tipWarn("<@spring.message code='ai.chat.noSession' />");
				return;
			}

			var question = (pm.input || "").trim();

			if(!question)
			{
				$.tipWarn("<@spring.message code='ai.chat.questionRequired' />");
				return;
			}

			pm.input = "";
			pm.asking = true;
			pm.messages.push({ role: "USER", content: question });

			var current = { role: "ASSISTANT", content: "", sql: "", result: null, chart: null, error: "", recordId: null,
				lineage: null, editing: false, running: false, sqlDraft: "" };
			pm.messages.push(current);
			po.scrollToBottom();

			po.ask(question, current, function()
			{
				pm.asking = false;
				po.scrollToBottom();
			});
		},

		hasLineage: function(lineage)
		{
			if(!lineage)
				return false;

			return (lineage.tables && lineage.tables.length > 0)
				|| (lineage.filters && lineage.filters.length > 0)
				|| (lineage.timeConditions && lineage.timeConditions.length > 0)
				|| (lineage.groupBy && lineage.groupBy.length > 0)
				|| (lineage.orderBy && lineage.orderBy.length > 0)
				|| lineage.limit;
		},

		onCopySql: function(message)
		{
			po.copyText(message.sql);
			$.tipSuccess("<@spring.message code='ai.chat.copied' />");
		},

		onEditSql: function(message)
		{
			message.sqlDraft = message.sql;
			message.editing = true;
		},

		onCancelEditSql: function(message)
		{
			message.editing = false;
			message.sqlDraft = "";
		},

		onRunSql: function(message)
		{
			var pm = po.vuePageModel();

			if(message.running)
				return;

			if(!message.sqlDraft)
			{
				$.tipWarn("<@spring.message code='ai.chat.runSqlEmpty' />");
				return;
			}

			message.running = true;

			po.ajax("/ai/chat/runSql",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { sessionId: pm.selectedSession.id, sql: message.sqlDraft },
				success: function(data)
				{
					message.editing = false;

					if(data.success)
					{
						message.sql = message.sqlDraft;
						message.result = data;
						message.error = "";
					}
					else
					{
						message.error = data.error || "<@spring.message code='ai.chat.error' />";
					}
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.chat.error' />");
				},
				complete: function()
				{
					message.running = false;
				}
			});
		},

		suggestError: function(error)
		{
			if(!error)
				return "";

			if(error.indexOf("未能在数据源中找到") >= 0
				|| error.indexOf("没有找到") >= 0)
				return "<@spring.message code='ai.chat.hintNoTable' />";

			if(error.indexOf("SQL未通过校验") >= 0)
				return "<@spring.message code='ai.chat.hintInvalidSql' />";

			if(error.indexOf("SQL执行失败") >= 0)
				return "<@spring.message code='ai.chat.hintExecute' />";

			if(error.indexOf("模型") >= 0)
				return "<@spring.message code='ai.chat.hintModel' />";

			return "";
		},

		onSaveReport: function(message)
		{
			var pm = po.vuePageModel();

			pm.reportForm =
			{
				show: true,
				saving: false,
				title: (pm.selectedSession.title || "AI-分析报表"),
				message: message
			};
		},

		onConfirmSaveReport: function()
		{
			var pm = po.vuePageModel();
			var form = pm.reportForm;
			var message = form.message;
			var result = message.result;

			form.saving = true;

			po.ajax("/ai/chat/saveReport",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: pm.selectedSession.schemaId,
					title: form.title,
					answer: message.content,
					sql: message.sql,
					columns: (result ? result.columns : []),
					rows: (result ? result.rows : []),
					truncated: (result ? result.truncated : false),
					recordId: message.recordId || null
				},
				success: function(data)
				{
					if(data.success)
					{
						form.show = false;
						$.tipSuccess("<@spring.message code='ai.chat.savedReport' />");
						window.open(po.concatContextPath("/dv/" + data.dashboardId), "_blank");
					}
					else
					{
						$.tipError(data.error || "<@spring.message code='ai.chat.saveFailed' />");
					}
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.chat.saveFailed' />");
				},
				complete: function()
				{
					form.saving = false;
				}
			});
		},

		onSaveDataSet: function(message)
		{
			var pm = po.vuePageModel();

			pm.dataSetForm =
			{
				show: true,
				saving: false,
				name: (pm.selectedSession.title || "AI-分析") + "-数据集",
				message: message
			};
		},

		onConfirmSaveDataSet: function()
		{
			var pm = po.vuePageModel();
			var form = pm.dataSetForm;

			form.saving = true;

			po.ajax("/ai/chat/saveDataSet",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: pm.selectedSession.schemaId,
					sql: form.message.sql,
					name: form.name,
					recordId: form.message.recordId || null
				},
				success: function()
				{
					form.show = false;
					$.tipSuccess("<@spring.message code='ai.chat.saveSuccess' />");
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.chat.saveFailed' />");
				},
				complete: function()
				{
					form.saving = false;
				}
			});
		},

		onSaveDashboard: function(message)
		{
			var pm = po.vuePageModel();

			if(!message.chart)
			{
				$.tipWarn("<@spring.message code='ai.chat.noChart' />");
				return;
			}

			var plan =
			{
				title: (pm.selectedSession.title || "AI-分析"),
				gridColumns: 12,
				charts:
				[
					{
						title: message.chart.title || "图表",
						pluginId: message.chart.pluginId,
						fields: message.chart.fields,
						config: message.chart.config || {},
						row: 0,
						col: 0,
						rowSpan: 1,
						colSpan: 12
					}
				]
			};

			po.ajax("/ai/dashboard/save",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: pm.selectedSession.schemaId,
					sql: message.sql,
					plan: plan,
					recordId: message.recordId || null
				},
				success: function(data)
				{
					if(data.success)
					{
						$.tipSuccess("<@spring.message code='ai.chat.savedDashboard' />");
						window.open(po.concatContextPath("/dv/" + data.dashboardId), "_blank");
					}
					else
					{
						$.tipError(data.error || "<@spring.message code='ai.chat.saveFailed' />");
					}
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.chat.saveFailed' />");
				}
			});
		},

		onExportCsv: function(message)
		{
			var result = message.result;

			if(!result || !result.rows)
				return;

			var lines = [];
			lines.push(result.columns.map(po.csvValue).join(","));

			for(var i=0; i<result.rows.length; i++)
				lines.push(result.rows[i].map(po.csvValue).join(","));

			var blob = new Blob(["﻿" + lines.join("\r\n")], { type: "text/csv;charset=utf-8" });
			var link = document.createElement("a");
			link.href = URL.createObjectURL(blob);
			link.download = "ai-chat-result.csv";
			document.body.appendChild(link);
			link.click();
			document.body.removeChild(link);
			URL.revokeObjectURL(link.href);
		}
	});

	po.loadSessions = function()
	{
		var pm = po.vuePageModel();

		po.ajax("/ai/chat/session/pagingQueryData",
		{
			type: "POST",
			contentType: "application/json",
			dataType: "json",
			data: {},
			success: function(pagingData)
			{
				pm.sessions = pagingData.items || [];
			}
		});
	};

	po.openSelect = function(url, callback)
	{
		po.openTableDialog(url,
		{
			width: "55vw",
			position: "right",
			closeOnEscape: true,
			pageParam:
			{
				select: callback
			}
		});
	};

	po.scrollToBottom = function()
	{
		setTimeout(function()
		{
			var area = po.element(".chat-message-area")[0];

			if(area)
				area.scrollTop = area.scrollHeight;
		}, 0);
	};

	po.normalizeMessage = function(message)
	{
		var re =
		{
			role: message.role,
			content: message.content || "",
			sql: message.sql || "",
			error: message.error || "",
			chart: null,
			result: null,
			lineage: message.lineage || null,
			editing: false,
			running: false,
			sqlDraft: ""
		};

		if(message.resultSummary)
		{
			try
			{
				re.resultSummary = JSON.parse(message.resultSummary);
			}
			catch(e)
			{
				re.resultSummary = null;
			}
		}

		return re;
	};

	po.ask = function(question, current, onFinish)
	{
		var pm = po.vuePageModel();

		fetch(po.concatContextPath("/ai/chat/session/" + pm.selectedSession.id + "/ask"),
		{
			method: "POST",
			headers: { "Content-Type": "application/json" },
			body: JSON.stringify({ question: question })
		})
		.then(function(response)
		{
			if(!response.ok || !response.body)
				throw new Error("HTTP " + response.status);

			var reader = response.body.getReader();
			var decoder = new TextDecoder("utf-8");
			var buffer = "";

			function handleBlock(block)
			{
				var eventName = "message";
				var dataText = "";

				var lines = block.split("\n");

				for(var i=0; i<lines.length; i++)
				{
					var line = lines[i];

					if(line.indexOf("event:") == 0)
						eventName = line.substring(6).trim();
					else if(line.indexOf("data:") == 0)
						dataText += line.substring(5).trim();
				}

				if(!dataText)
					return;

				var data;

				try
				{
					data = JSON.parse(dataText);
				}
				catch(e)
				{
					return;
				}

				if(eventName == "sql")
				{
					current.sql = data.sql;
					current.lineage = data.lineage || null;
				}
				else if(eventName == "result")
				{
					current.result = data;
				}
				else if(eventName == "delta")
				{
					current.content += (data.text || "");
				}
				else if(eventName == "done")
				{
					current.chart = data.chart;
					current.recordId = data.recordId;
				}
				else if(eventName == "error")
				{
					current.error = data.message || "<@spring.message code='ai.chat.error' />";
				}

				po.scrollToBottom();
			}

			function pump()
			{
				return reader.read().then(function(chunk)
				{
					if(chunk.done)
					{
						if(buffer.length > 0)
							handleBlock(buffer);

						return;
					}

					buffer += decoder.decode(chunk.value, { stream: true });

					var index = buffer.indexOf("\n\n");

					while(index > -1)
					{
						handleBlock(buffer.substring(0, index));
						buffer = buffer.substring(index + 2);
						index = buffer.indexOf("\n\n");
					}

					return pump();
				});
			}

			return pump();
		})
		.catch(function()
		{
			current.error = "<@spring.message code='ai.chat.error' />";
		})
		.then(function()
		{
			onFinish();
		});
	};

	po.csvValue = function(value)
	{
		if(value === null || value === undefined)
			return "";

		var text = String(value);

		if(text.indexOf(",") > -1 || text.indexOf("\"") > -1 || text.indexOf("\n") > -1)
			text = "\"" + text.replace(/"/g, "\"\"") + "\"";

		return text;
	};

	po.copyText = function(text)
	{
		if(navigator.clipboard)
		{
			navigator.clipboard.writeText(text);
			return;
		}

		var textarea = document.createElement("textarea");
		textarea.value = text;
		document.body.appendChild(textarea);
		textarea.select();
		document.execCommand("copy");
		document.body.removeChild(textarea);
	};

	po.vueMounted(function()
	{
		po.loadSessions();
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl" />
</body>
</html>
