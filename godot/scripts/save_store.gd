class_name EcosSaveStore
extends RefCounted
const CAMPAIGN = preload("res://scripts/campaign.gd")
const SAVE_PATH = "user://campanha.json"

static func validate(data: Variant) -> String:
	if not data is Dictionary: return "Documento inválido."
	for key in ["version","heroClass","heroName","xp","hp","resource","map","x","y","checkpoint","cx","cy","coins","deaths","hard","equipped","facts","defeated","items"]:
		if not data.has(key): return "Campo ausente: "+key
	if data.version!=1 or data.heroClass not in ["MAGO","GUERREIRO"]: return "Versão ou classe inválida."
	if not data.heroName is String or data.heroName.strip_edges().is_empty() or data.heroName.length()>40: return "Nome inválido."
	for key in ["version","xp","hp","resource","map","checkpoint","coins","deaths","equipped"]:
		if not _integer(data[key]): return "Campo inteiro inválido: "+key
	if data.xp<0 or data.xp>1000000 or data.map<0 or data.map>7 or data.checkpoint<0 or data.checkpoint>7: return "Mapa ou experiência inválidos."
	var maps=JSON.parse_string(FileAccess.get_file_as_string("res://data/maps.json")).maps
	var level=4 if data.xp>=130 else (3 if data.xp>=80 else (2 if data.xp>=30 else 1))
	if data.hp<0 or data.hp>(100 if data.heroClass=="MAGO" else 120)+(level-1)*20: return "Vida fora dos limites."
	if data.resource<0 or data.resource>(60 if data.heroClass=="MAGO" else 100): return "Recurso inválido."
	for key in ["coins","deaths"]:
		if data[key]<0 or data[key]>1000000: return "Contador inválido."
	for key in ["x","y","cx","cy"]:
		if not (data[key] is int or data[key] is float) or not is_finite(data[key]): return "Coordenada inválida."
	if data.x<0 or data.x>maps[int(data.map)].width-30 or data.y< -100 or data.y>610: return "Posição inválida."
	if data.cx<0 or data.cx>maps[int(data.checkpoint)].width-30 or data.cy< -100 or data.cy>500: return "Checkpoint inválido."
	if not data.hard is bool: return "Dificuldade inválida."
	if not data.facts is Array or not data.defeated is Array or not data.items is Array or data.items.size()>64: return "Listas inválidas."
	var allowed=["missaoTomas","tomas","resgateEntregue","erva1","erva2","ervasEntregues","bau1","bau2","bau3","reliquia","runa1","runa2","atalho","selo","grom","forja","restaurou","libertou","seloSino","nomesVivos","nomesVeu"]
	var ids=[]
	for map in maps:
		for enemy in map.enemies: ids.append(enemy.id)
	for fact in data.facts:
		if fact not in allowed: return "Fato desconhecido."
	for id in data.defeated:
		if id not in ids: return "Encontro desconhecido."
	var facts=data.facts; var dead=data.defeated; var choice="restaurou" in facts or "libertou" in facts
	if ("grom" in facts)!=("grom" in dead) or "reliquia" in facts and "sentinela" not in dead: return "Progresso inconsistente."
	if "selo" in facts and "grom" not in facts or "restaurou" in facts and "libertou" in facts or choice and "selo" not in facts: return "Escolha do primeiro selo inválida."
	if "runa2" in facts and "runa1" not in facts: return "Runas inconsistentes."
	if max(data.map,data.checkpoint)>=5 and not choice: return "Primeiro selo pendente."
	if "seloSino" in facts and "vespera" not in dead or max(data.map,data.checkpoint)>=7 and "seloSino" not in facts: return "Segundo selo pendente."
	if "nomesVivos" in facts and "nomesVeu" in facts: return "Finais incompatíveis."
	if ("nomesVivos" in facts or "nomesVeu" in facts) and ("arquivista" not in dead or "seloSino" not in facts): return "Final inconsistente."
	if data.equipped< -1 or data.equipped>=data.items.size(): return "Equipamento inválido."
	var weapons=[]
	for index in data.items.size():
		var item=data.items[index]
		if not item is Dictionary: return "Item inválido."
		for key in ["name","description","type","value"]:
			if not item.has(key): return "Campo de item ausente."
		if not item.name is String or item.name.strip_edges().is_empty() or item.name.length()>80 or not item.description is String or item.description.length()>200: return "Descrição de item inválida."
		if item.type not in ["arma","pocao"] or not _integer(item.value) or item.value<1 or item.value>(50 if item.type=="arma" else 200): return "Valor de item inválido."
		if item.type=="arma":
			if item.name in weapons: return "Arma duplicada."
			weapons.append(item.name)
		if index==data.equipped and item.type!="arma": return "Poção equipada como arma."
	return ""

static func _integer(value: Variant) -> bool:
	return (value is int or value is float) and is_finite(float(value)) and floorf(float(value))==float(value)

static func read_data(path: String=SAVE_PATH) -> Dictionary:
	if not FileAccess.file_exists(path): return {"ok":false,"error":"Nenhuma jornada salva neste local."}
	var file=FileAccess.open(path,FileAccess.READ)
	if file==null: return {"ok":false,"error":"Não foi possível ler o arquivo."}
	if file.get_length()>131072: return {"ok":false,"error":"Arquivo grande demais."}
	var parser=JSON.new()
	if parser.parse(file.get_as_text())!=OK: return {"ok":false,"error":"Save JSON inválido."}
	var parsed=parser.data; var error=validate(parsed)
	return {"ok":error.is_empty(),"error":error,"data":parsed}

static func write_data(data: Dictionary,path: String=SAVE_PATH) -> String:
	var error=validate(data)
	if not error.is_empty(): return error
	var absolute=ProjectSettings.globalize_path(path)
	var temp=absolute+".tmp"; var old=absolute+".old"
	var file=FileAccess.open(temp,FileAccess.WRITE)
	if file==null: return "Não foi possível criar arquivo temporário."
	file.store_string(JSON.stringify(data,"\t")); file.flush(); var write_error=file.get_error(); file.close()
	if write_error!=OK: return "Falha ao gravar o arquivo temporário."
	if FileAccess.file_exists(absolute):
		if read_data(absolute).ok:
			var copied=DirAccess.copy_absolute(absolute,absolute+".bak")
			if copied!=OK: return "Falha ao preservar o backup."
		if FileAccess.file_exists(old): DirAccess.remove_absolute(old)
		if DirAccess.rename_absolute(absolute,old)!=OK: return "Não foi possível substituir o save anterior."
	var moved=DirAccess.rename_absolute(temp,absolute)
	if moved!=OK:
		if FileAccess.file_exists(old): DirAccess.rename_absolute(old,absolute)
		return "Falha ao concluir o save. O anterior foi preservado."
	if FileAccess.file_exists(old): DirAccess.remove_absolute(old)
	return ""

static func restore(data: Dictionary):
	if not validate(data).is_empty(): return null
	var game=CAMPAIGN.new(data.heroClass=="MAGO",data.heroName,data.hard)
	game.reward(data.xp); game.hp=data.hp; game.resource=data.resource; game.coins=data.coins; game.deaths=data.deaths
	game.items=data.items.duplicate(true); game.equipped=data.equipped
	for fact in data.facts: game.facts[fact]=true
	for id in data.defeated: game.defeated[id]=true
	game.checkpoint=data.checkpoint; game.checkpoint_x=data.cx; game.checkpoint_y=data.cy
	game.load_map(data.map,data.x,data.y); game.intro=false
	game.victory=game.facts.has("nomesVivos") or game.facts.has("nomesVeu")
	game.message=game.ending() if game.victory else "Jornada retomada em "+game.map_data.name+". "+game.objective()
	if not game.alive(): game.respawn()
	return game

static func read_java(path: String) -> Dictionary:
	var file=FileAccess.open(path,FileAccess.READ)
	if file==null or file.get_length()>65536: return {"ok":false,"error":"Save Java ausente ou grande demais."}
	var text=file.get_buffer(file.get_length()).get_string_from_ascii(); var properties={}
	for raw in text.split("\n"):
		var line=raw.strip_edges()
		if line.is_empty() or line.begins_with("#") or line.begins_with("!"): continue
		var split=-1; var escaped=false
		for index in line.length():
			var ch=line[index]
			if not escaped and ch in ["=",":"]: split=index; break
			escaped=not escaped if ch=="\\" else false
		if split<0: return {"ok":false,"error":"Linha properties não suportada."}
		properties[_decode_java(line.left(split))]=_decode_java(line.substr(split+1))
	var translation={"version":"versao","heroClass":"classe","heroName":"nome","xp":"xp","hp":"vida","resource":"recurso","map":"mapa","x":"x","y":"y","checkpoint":"checkpoint","cx":"cx","cy":"cy","coins":"moedas","deaths":"mortes","equipped":"equipada"}
	var data={}
	for key in translation:
		var source=translation[key]
		if not properties.has(source): return {"ok":false,"error":"Campo ausente: "+source}
		if key in ["heroClass","heroName"]: data[key]=properties[source]
		else:
			if not properties[source].is_valid_float(): return {"ok":false,"error":"Número inválido: "+source}
			data[key]=properties[source].to_float()
	for key in ["dificil","fatos","derrotados","itens"]:
		if not properties.has(key): return {"ok":false,"error":"Campo ausente: "+key}
	if properties.dificil not in ["true","false"]: return {"ok":false,"error":"Dificuldade inválida."}
	data.hard=properties.dificil=="true"; data.facts=Array(properties.fatos.split(",",false)); data.defeated=Array(properties.derrotados.split(",",false)); data.items=[]
	if not properties.itens.is_valid_int() or properties.itens.to_int()<0 or properties.itens.to_int()>64: return {"ok":false,"error":"Quantidade de itens inválida."}
	for index in properties.itens.to_int():
		var prefix="item.%d."%index; var item={}
		for pair in [["name","nome"],["description","descricao"],["type","tipo"],["value","valor"]]:
			if not properties.has(prefix+pair[1]): return {"ok":false,"error":"Item incompleto."}
			var value=properties[prefix+pair[1]]
			if pair[0]=="value" and not value.is_valid_int(): return {"ok":false,"error":"Item com valor inválido."}
			item[pair[0]]=value.to_int() if pair[0]=="value" else value
		data.items.append(item)
	var error=validate(data)
	return {"ok":error.is_empty(),"error":error,"data":data}

static func _decode_java(text: String) -> String:
	var result=""; var index=0
	while index<text.length():
		if text[index]!="\\" or index+1>=text.length(): result+=text[index]; index+=1; continue
		index+=1; var ch=text[index]
		if ch=="u" and index+4<text.length(): result+=String.chr(text.substr(index+1,4).hex_to_int()); index+=5; continue
		result+={"n":"\n","r":"\r","t":"\t","f":"\f"}.get(ch,ch); index+=1
	return result
