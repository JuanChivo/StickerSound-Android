from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
import subprocess
out=Path("app/src/main/assets/1")
out.mkdir(parents=True,exist_ok=True)
font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",68)
for name,caption,voice,color in [("hola","¡HOLA!","Hola",(255,211,72,255)),("risa","¡JA JA!","Ja, ja, ja",(255,168,56,255)),("gol","¡GOOOL!","Gooool",(50,195,110,255))]:
 im=Image.new("RGBA",(512,512))
 d=ImageDraw.Draw(im)
 d.ellipse((80,20,432,372),fill=color,outline="white",width=8)
 d.ellipse((168,118,202,165),fill="#17252a")
 d.ellipse((310,118,344,165),fill="#17252a")
 d.arc((156,126,356,302),0,180,fill="#17252a",width=15)
 d.text((256,436),caption,font=font,anchor="mm",fill="#142629",stroke_width=6,stroke_fill="white")
 im.save(out/(name+".webp"),"WEBP",lossless=True)
 if name=="hola": im.resize((96,96),Image.Resampling.LANCZOS).save(out/"tray.png")
 wav=out/(name+".wav")
 subprocess.run(["espeak-ng","-v","es","-s","145","-w",str(wav),voice],check=True)
 opus=out/(name+".opus")
 subprocess.run(["ffmpeg","-loglevel","error","-y","-i",str(wav),"-ac","1","-ar","48000","-af","loudnorm","-c:a","libopus","-b:a","32k","-map_metadata","-1",str(opus)],check=True)
 wav.unlink()
 assert (out/(name+".webp")).stat().st_size<=100000
 assert opus.stat().st_size<=1000000
 assert float(subprocess.check_output(["ffprobe","-v","error","-show_entries","format=duration","-of","default=nw=1:nk=1",str(opus)]))<=10
