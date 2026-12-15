class_name EcosBody
extends RefCounted
## Física lateral portada de CorpoPlataforma.java. Coordenadas originais: Y cresce para baixo.
var x: float
var y: float
var w: float
var h: float
var vx: float = 0.0
var vy: float = 0.0
var grounded: bool = false
var coyote: float = 0.0
var buffer: float = 0.0
var ignore_platform: float = 0.0

func _init(px: float = 0, py: float = 0, width: float = 30, height: float = 54):
	x = px; y = py; w = width; h = height

func center() -> float:
	return x + w / 2.0

func bottom() -> float:
	return y + h

func overlap(bx: float, by: float, bw: float, bh: float) -> bool:
	return x + w > bx and y + h > by and x < bx + bw and y < by + bh

func reposition(px: float, py: float):
	x = px; y = py; vx = 0; vy = 0; grounded = false
	coyote = 0; buffer = 0; ignore_platform = 0

func jump():
	buffer = 0.14

func release_jump():
	if vy < -200: vy *= 0.46

func drop():
	ignore_platform = 0.22; grounded = false; y += 3

func move(desired: float, dt: float):
	var acceleration = (6000.0 if desired == 0 else 4200.0) * (1.0 if grounded else 0.85)
	vx = move_toward(vx, desired, acceleration * dt)

func step(dt: float, blocks: Array):
	if not is_finite(dt) or dt <= 0: return
	var count = maxi(1, int(ceil(minf(dt, 0.25) / (1.0 / 120.0))))
	for n in count:
		_integrate(minf(dt, 0.25) / count, blocks)

func _integrate(dt: float, blocks: Array):
	coyote = 0.11 if grounded else maxf(0, coyote - dt)
	buffer = maxf(0, buffer - dt); ignore_platform = maxf(0, ignore_platform - dt)
	if buffer > 0 and coyote > 0:
		vy = -650; grounded = false; coyote = 0; buffer = 0
	vy = minf(820, vy + 1550 * dt)
	x += vx * dt
	for b in blocks:
		if not b.oneWay and overlap(b.x, b.y, b.w, b.h):
			if vx > 0: x = b.x - w
			elif vx < 0: x = b.x + b.w
			vx = 0
	var previous_bottom = bottom()
	y += vy * dt; grounded = false
	for b in blocks:
		if not overlap(b.x, b.y, b.w, b.h): continue
		if b.oneWay and (ignore_platform > 0 or vy < 0 or previous_bottom > b.y + 1): continue
		if vy >= 0 and previous_bottom <= b.y + 8:
			y = b.y - h; vy = 0; grounded = true
		elif not b.oneWay and vy < 0:
			y = b.y + b.h; vy = 0

func can_jump(speed: float, target: float, map_data: Dictionary) -> bool:
	var prediction = EcosBody.new(x, y, w, h)
	prediction.grounded = true; prediction.jump()
	var airborne = false
	for n in 150:
		prediction.move(speed, 1.0 / 120.0); prediction.step(1.0 / 120.0, map_data.blocks)
		if prediction.x < 0 or prediction.x + w > map_data.width or prediction.y > 620: return false
		airborne = airborne or not prediction.grounded
		if airborne and prediction.grounded:
			return absf(target - prediction.center()) + 20 < absf(target - center())
	return false
