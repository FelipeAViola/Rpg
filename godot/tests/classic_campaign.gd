extends SceneTree
const CLASSIC=preload("res://scripts/classic.gd")
func _initialize():
	var failures=0
	for mage in [false,true]:
		var game=CLASSIC.new(mage,"Teste"); game.rng.seed=42; var turns=0
		while game.state not in ["defeat","victory"] and turns<500:
			turns+=1
			if game.state=="exploration": game.advance_room(); continue
			if game.hp<game.max_hp-30 and "pocao" in game.inventory: game.use_item(game.inventory.find("pocao")); continue
			if mage and game.resource<30 and "mana" in game.inventory: game.use_item(game.inventory.find("mana")); continue
			var action="special" if game.resource>=(30 if mage else 100) else "light"
			if mage and action=="light" and game.hp>game.max_hp*0.35 and game.enemy.hp>maxi(1,game.attack-int(game.enemy.defense)): action="blood"
			game.act(action)
		print("CLASSICO: %s; estado %s; sala %d; vida %d; turnos %d"%["Mago" if mage else "Guerreiro",game.state,game.room,game.hp,turns])
		if game.state!="victory": failures+=1
	quit(failures)
