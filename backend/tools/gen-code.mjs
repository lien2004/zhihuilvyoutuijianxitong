/**
 * 实体/Mapper/Service 代码生成器
 * 用法：node tools/gen-code.mjs
 * 读取 ../sql/travel_agent_db.sql 中的 CREATE TABLE，为每张表生成：
 *   entity/XxxEntity.java / mapper/XxxMapper.java / service/XxxService.java / service/impl/XxxServiceImpl.java
 * 新增表后重新运行即可补充样板代码。
 */
import { readFileSync, writeFileSync, mkdirSync, existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const sqlPath = join(root, '..', 'sql', 'travel_agent_db.sql');
const javaDir = join(root, 'src', 'main', 'java', 'com', 'travel');

const TYPE_MAP = [
  [/^(tinyint|bit|boolean)/, 'Integer'],
  [/^(bigint)/, 'Long'],
  [/^(int|integer|smallint|mediumint)/, 'Integer'],
  [/^(decimal|numeric)/, 'BigDecimal'],
  [/^(double|float)/, 'Double'],
  [/^(datetime|timestamp)/, 'LocalDateTime'],
  [/^(date|year)/, 'LocalDate'],
  [/^(time)/, 'LocalTime'],
  [/^(json|varchar|char|text|mediumtext|longtext|enum|set|blob)/, 'String'],
];

const CLASS_NAME_FIX = { orders: 'Order' };

const pascal = (s) =>
  s.split('_').map((w) => w.charAt(0).toUpperCase() + w.slice(1)).join('');
const camel = (s) => {
  const p = pascal(s);
  return p.charAt(0).toLowerCase() + p.slice(1);
};

const sql = readFileSync(sqlPath, 'utf8');
const tableRe = /CREATE TABLE `(\w+)`\s*\(([\s\S]*?)\)\s*ENGINE[^;]*?COMMENT\s*=\s*'([^']*)'/g;

let created = 0;
for (const [, table, body, tableComment] of sql.matchAll(tableRe)) {
  const cls = CLASS_NAME_FIX[table] || pascal(table);

  const fields = [];
  for (const line of body.split('\n')) {
    // 兼容带引号默认值的列，如：`role` varchar(20) DEFAULT 'admin' COMMENT '角色'
    const m = line.trim()
        .match(/^`(\w+)`\s+([a-zA-Z]+)(?:\([^)]*\))?.*COMMENT\s+'([^']*)'\s*,?\s*$/);
    if (!m) continue;
    const [, col, rawType, comment] = m;
    const javaType = (TYPE_MAP.find(([re]) => re.test(rawType)) || [, 'String'])[1];
    fields.push({ col, javaType, comment, isId: col.endsWith('_id') && fields.length === 0 });
  }

  const needBigDecimal = fields.some((f) => f.javaType === 'BigDecimal');
  const needLocalDate = fields.some((f) => f.javaType === 'LocalDate');
  const needLocalDateTime = fields.some((f) => f.javaType === 'LocalDateTime');
  const needLocalTime = fields.some((f) => f.javaType === 'LocalTime');

  const entity = `package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
${needBigDecimal ? '\nimport java.math.BigDecimal;' : ''}${needLocalDate ? '\nimport java.time.LocalDate;' : ''}${needLocalDateTime ? '\nimport java.time.LocalDateTime;' : ''}${needLocalTime ? '\nimport java.time.LocalTime;' : ''}

/**
 * ${tableComment}
 */
@Data
@TableName("${table}")
public class ${cls} {

${fields
  .map(
    (f) => `    /**
     * ${f.comment}
     */
    ${f.isId ? '@TableId(type = IdType.AUTO)\n    ' : ''}private ${f.javaType} ${f.col.endsWith('_id') && f.isId ? camel(f.col) : camel(f.col)};`
  )
  .join('\n\n')}
}
`;

  const mapper = `package com.travel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.travel.entity.${cls};

/**
 * ${tableComment} Mapper
 */
public interface ${cls}Mapper extends BaseMapper<${cls}> {
}
`;

  const service = `package com.travel.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.${cls};

/**
 * ${tableComment} Service
 */
public interface ${cls}Service extends IService<${cls}> {
}
`;

  const impl = `package com.travel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.${cls};
import com.travel.mapper.${cls}Mapper;
import com.travel.service.${cls}Service;
import org.springframework.stereotype.Service;

/**
 * ${tableComment} Service 实现
 */
@Service
public class ${cls}ServiceImpl extends ServiceImpl<${cls}Mapper, ${cls}> implements ${cls}Service {
}
`;

  const files = [
    ['entity', `${cls}.java`, entity],
    ['mapper', `${cls}Mapper.java`, mapper],
    ['service', `${cls}Service.java`, service],
    ['service/impl', `${cls}ServiceImpl.java`, impl],
  ];
  for (const [dir, fileName, content] of files) {
    const d = join(javaDir, dir);
    mkdirSync(d, { recursive: true });
    const f = join(d, fileName);
    if (existsSync(f)) continue; // 已存在的文件不覆盖（保留手写业务代码）
    writeFileSync(f, content);
  }
  created++;
  console.log('generated:', table, '->', cls);
}
console.log('total tables:', created);
