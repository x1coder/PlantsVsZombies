param([string]$OutputFile, [switch]$Pool, [switch]$Title, [switch]$Bowling, [switch]$Column, [switch]$Boss, [switch]$Vase, [switch]$Roof)
# 开发期转换原 mainmusic.mo3。起始位置取自原版 Music.cpp。
# 游戏运行只读取 PCM，不加载开发工具的 DLL。
$ErrorActionPreference='Stop'
if ($Boss) { $startOrder=0x9e; $endOrder=0xa6; $track='Brainiac Maniac'; $name='boss_music.wav' }
elseif ($Column) { $startOrder=0xd4; $endOrder=0xdd; $track='Ultimate Battle'; $name='column_music.wav' }
elseif ($Bowling) { $startOrder=0xa6; $endOrder=0xb1; $track='Loonboon'; $name='bowling_music.wav' }
elseif ($Vase) { $startOrder=0xb1; $endOrder=0xb8; $track='Cerebrawl'; $name='vase_music.wav' }
elseif ($Roof) { $startOrder=0xb8; $endOrder=0xd4; $track='Graze the Roof'; $name='roof_music.wav' }
elseif ($Title) { $startOrder=0x98; $endOrder=0x9e; $track='Crazy Dave'; $name='title.wav' }
elseif ($Pool) { $startOrder=0x5e; $endOrder=0x7d; $track='Watery Graves'; $name='pool.wav' }
else { $startOrder=0x30; $endOrder=0x5c; $track='Moongrains'; $name='night.wav' }
if (!$OutputFile) { $OutputFile=Join-Path $PSScriptRoot "..\resources\audio\$name" }
$moduleFile=Join-Path $PSScriptRoot 'night2-reference\mainmusic.mo3'
$decoderFile=Join-Path $PSScriptRoot 'night2-reference\openmpt\bin\amd64\libopenmpt.dll'
[Runtime.InteropServices.NativeLibrary]::Load($decoderFile) | Out-Null
Add-Type -TypeDefinition @'
using System;
using System.IO;
using System.Text;
using System.Runtime.InteropServices;
public static class NightMusicRenderer {
 const string Lib="libopenmpt.dll";
 [DllImport(Lib,CallingConvention=CallingConvention.Cdecl)] static extern IntPtr openmpt_module_create_from_memory2(byte[] bytes,UIntPtr size,IntPtr log,IntPtr user,IntPtr errorFunc,IntPtr errorUser,out int error,out IntPtr message,IntPtr ctls);
 [DllImport(Lib,CallingConvention=CallingConvention.Cdecl)] static extern double openmpt_module_set_position_order_row(IntPtr m,int order,int row);
 [DllImport(Lib,CallingConvention=CallingConvention.Cdecl)] static extern int openmpt_module_set_repeat_count(IntPtr m,int count);
 [DllImport(Lib,CallingConvention=CallingConvention.Cdecl)] static extern int openmpt_module_get_current_order(IntPtr m);
 [DllImport(Lib,CallingConvention=CallingConvention.Cdecl)] static extern UIntPtr openmpt_module_read_interleaved_stereo(IntPtr m,int rate,UIntPtr count,short[] data);
 [DllImport(Lib,CallingConvention=CallingConvention.Cdecl)] static extern void openmpt_module_destroy(IntPtr m);
 public static string Render(byte[] source,string output,int startOrder,int endOrder,string name) {
  int error;IntPtr message;IntPtr m=openmpt_module_create_from_memory2(source,(UIntPtr)source.Length,IntPtr.Zero,IntPtr.Zero,IntPtr.Zero,IntPtr.Zero,out error,out message,IntPtr.Zero);
  if(m==IntPtr.Zero)throw new Exception("MO3 decode failed: "+error);
  try {
   openmpt_module_set_repeat_count(m,0);openmpt_module_set_position_order_row(m,startOrder,0);
   using(var pcm=new MemoryStream())using(var writer=new BinaryWriter(pcm)) {
    short[] samples=new short[512*2];int previous=-1;bool advanced=false;long frames=0;
    while(frames<44100L*240) {
     int order=openmpt_module_get_current_order(m);
     if(advanced && (order<previous || order<startOrder || order>=endOrder))break;
     if(previous!=order){Console.WriteLine(name+" order: "+order);previous=order;}
     if(order>startOrder)advanced=true;
     int count=(int)openmpt_module_read_interleaved_stereo(m,44100,(UIntPtr)512,samples);if(count==0)break;
     for(int i=0;i<count*2;i++)writer.Write(samples[i]);frames+=count;
    }
    if(frames<44100*30)throw new Exception(name+" segment too short");
    using(var wav=new BinaryWriter(File.Create(output))) {
     wav.Write(Encoding.ASCII.GetBytes("RIFF"));wav.Write((int)(36+pcm.Length));wav.Write(Encoding.ASCII.GetBytes("WAVEfmt "));wav.Write(16);wav.Write((short)1);wav.Write((short)2);wav.Write(44100);wav.Write(176400);wav.Write((short)4);wav.Write((short)16);wav.Write(Encoding.ASCII.GetBytes("data"));wav.Write((int)pcm.Length);wav.Write(pcm.ToArray());
    }
    return name+" order 0x"+startOrder.ToString("X")+", "+(frames/44100.0).ToString("F2")+" seconds, 44100 Hz 16-bit stereo";
   }
  }finally{openmpt_module_destroy(m);}
 }
}
'@
[NightMusicRenderer]::Render([IO.File]::ReadAllBytes($moduleFile),[IO.Path]::GetFullPath($OutputFile),$startOrder,$endOrder,$track)
